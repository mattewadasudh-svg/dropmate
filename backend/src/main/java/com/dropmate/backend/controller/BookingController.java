package com.dropmate.backend.controller;

import com.dropmate.backend.model.*;
import com.dropmate.backend.repository.*;
import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/bookings")
public class BookingController {
    private final BookingRepository bookings;
    private final TripRepository trips;
    private final UserRepository users;
    private final SecureRandom random = new SecureRandom();
    @Autowired private PaymentRepository payments;
    @Autowired private SimpMessagingTemplate live;

    public BookingController(BookingRepository bookings, TripRepository trips, UserRepository users) {
        this.bookings = bookings;
        this.trips = trips;
        this.users = users;
    }

    record BookingRequest(Long tripId, String itemCategory, String itemDescription,
                          BigDecimal weightKg, String receiverName, String receiverPhone) {}
    record BookingResponse(Long id, String pickupOtp, String deliveryOtp, BigDecimal amount) {}

    @PostMapping
    @Transactional
    public BookingResponse book(@AuthenticationPrincipal Jwt jwt, @RequestBody BookingRequest r) {
        User sender = users.findById(Long.valueOf(jwt.getSubject())).orElseThrow();
        Trip trip = trips.findById(r.tripId()).orElseThrow();

        check(sender.isAadhaarVerified(), "Verify Aadhaar first");
        check(!trip.getTraveler().getId().equals(sender.getId()), "This is your own trip");
        check(trip.getDepartureTime().isAfter(LocalDateTime.now()), "Trip already left");
        check(r.weightKg() != null && r.weightKg().signum() > 0, "Invalid weight");

        Booking b = new Booking();
        b.setTrip(trip);
        b.setSender(sender);
        b.setItemCategory(r.itemCategory());
        b.setItemDescription(r.itemDescription());
        b.setWeightKg(r.weightKg());
        b.setReceiverName(r.receiverName());
        b.setReceiverPhone(r.receiverPhone());
        b.setPickupOtp(otp());
        b.setDeliveryOtp(otp());
        b.setStatus(Booking.Status.BOOKED);

        check(trips.reserve(trip.getId(), r.weightKg()) == 1, "Not enough space");
        bookings.save(b);
        return new BookingResponse(b.getId(), b.getPickupOtp(), b.getDeliveryOtp(),
                r.weightKg().multiply(trip.getPricePerKg()));
    }

    @PostMapping("/{id}/pickup")
    public String pickup(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
                         @RequestParam String otp) {
        Booking b = myDelivery(jwt, id);
        check(b.getStatus() == Booking.Status.BOOKED && otp.equals(b.getPickupOtp()), "Wrong OTP or step");
        check(payments.findByBookingId(id).map(p -> p.getStatus() == Payment.Status.HELD)
              .orElse(false), "Not paid yet");
        b.setStatus(Booking.Status.IN_TRANSIT);
        bookings.save(b);
        live.convertAndSend("/topic/parcel/" + id, (Object) Map.of("status", "IN_TRANSIT"));
        return "IN_TRANSIT";
    }

    @PostMapping("/{id}/deliver")
    public String deliver(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
                          @RequestParam String otp) {
        Booking b = myDelivery(jwt, id);
        check(b.getStatus() == Booking.Status.IN_TRANSIT && otp.equals(b.getDeliveryOtp()), "Wrong OTP or step");
        b.setStatus(Booking.Status.DELIVERED);
        bookings.save(b);
        payments.findByBookingId(id).ifPresent(p -> {
            p.setStatus(Payment.Status.RELEASED);
            payments.save(p);
        });
        live.convertAndSend("/topic/parcel/" + id, (Object) Map.of("status", "DELIVERED"));
        return "DELIVERED";
    }

    @PostMapping("/{id}/location")
    public String location(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
                           @RequestParam double lat, @RequestParam double lng) {
        Booking b = myDelivery(jwt, id);
        check(b.getStatus() == Booking.Status.IN_TRANSIT, "Not in transit");
        live.convertAndSend("/topic/parcel/" + id, (Object) Map.of("lat", lat, "lng", lng));
        return "SENT";
    }
        @org.springframework.beans.factory.annotation.Value("${razorpay.key}") private String key;
    @org.springframework.beans.factory.annotation.Value("${razorpay.secret}") private String secret;

    @PostMapping("/{id}/cancel")
    @Transactional(rollbackFor = Exception.class)   // undo everything if refund fails
    public String cancel(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) throws Exception {
        Booking b = bookings.findById(id).orElseThrow();
        Long me = Long.valueOf(jwt.getSubject());
        check(me.equals(b.getSender().getId()) || me.equals(b.getTrip().getTraveler().getId()),
              "Not your booking");
        check(bookings.move(id, Booking.Status.BOOKED, Booking.Status.CANCELLED) == 1,
              "Too late to cancel");
        trips.release(b.getTrip().getId(), b.getWeightKg());

        var p = payments.findByBookingId(id).orElse(null);
        if (p != null && p.getStatus() == Payment.Status.HELD) {
            p.setStatus(Payment.Status.REFUNDED);
            payments.save(p);
            new com.razorpay.RazorpayClient(key, secret).payments.refund(p.getRazorpayPaymentId());
        }
        return "CANCELLED";
    }
    // only this trip's traveler may update the parcel
    private Booking myDelivery(Jwt jwt, Long id) {
        Booking b = bookings.findById(id).orElseThrow();
        check(b.getTrip().getTraveler().getId().equals(Long.valueOf(jwt.getSubject())), "Not your trip");
        return b;
    }

    private String otp() {
        return String.valueOf(1000 + random.nextInt(9000));
    }

    private void check(boolean ok, String message) {
        if (!ok) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}