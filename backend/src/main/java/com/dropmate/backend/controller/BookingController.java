package com.dropmate.backend.controller;

import com.dropmate.backend.model.*;
import com.dropmate.backend.repository.*;
import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Map;
import org.springframework.beans.factory.annotation.*;
import org.springframework.http.HttpStatus;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/bookings")
public class BookingController {
    @Autowired private BookingRepository bookings;
    @Autowired private TripRepository trips;
    @Autowired private UserRepository users;
    @Autowired private PaymentRepository payments;
    @Autowired private SimpMessagingTemplate live;
    @Autowired private JavaMailSender mail;
    @Value("${razorpay.key}") private String key;
    @Value("${razorpay.secret}") private String secret;
    private final SecureRandom random = new SecureRandom();

    record BookingRequest(Long tripId, String itemCategory, String itemDescription, BigDecimal weightKg,
                          String receiverName, String receiverPhone, String receiverEmail) {}
    record BookingResponse(Long id, String pickupOtp, BigDecimal amount) {}

    @PostMapping
    @Transactional
    public BookingResponse book(@AuthenticationPrincipal Jwt jwt, @RequestBody BookingRequest r) {
        User sender = users.findById(Long.valueOf(jwt.getSubject())).orElseThrow();
        Trip trip = trips.findById(r.tripId()).orElseThrow();
        check(sender.isAadhaarVerified(), "Verify Aadhaar first");
        check(!trip.getTraveler().getId().equals(sender.getId()), "This is your own trip");
        check(trip.getDepartureTime().isAfter(LocalDateTime.now()), "Trip already left");
        check(r.weightKg() != null && r.weightKg().signum() > 0, "Invalid weight");
        check(r.receiverEmail() != null && r.receiverEmail().contains("@"), "Receiver email needed");

        Booking b = new Booking();
        b.setTrip(trip);
        b.setSender(sender);
        b.setItemCategory(r.itemCategory());
        b.setItemDescription(r.itemDescription());
        b.setWeightKg(r.weightKg());
        b.setReceiverName(r.receiverName());
        b.setReceiverPhone(r.receiverPhone());
        b.setReceiverEmail(r.receiverEmail());
        b.setPickupOtp(otp());
        b.setDeliveryOtp(otp());
        b.setStatus(Booking.Status.BOOKED);

        check(trips.reserve(trip.getId(), r.weightKg()) == 1, "Not enough space");
        bookings.save(b);
        return new BookingResponse(b.getId(), b.getPickupOtp(),
                r.weightKg().multiply(trip.getPricePerKg()));
    }

    @PostMapping("/{id}/pickup")
    public String pickup(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
                         @RequestParam String otp) {
                            
        Booking b = myDelivery(jwt, id);
        check(b.getStatus() == Booking.Status.BOOKED, "Wrong step");
        checkOtp(b, otp, b.getPickupOtp());        check(payments.findByBookingId(id).map(p -> p.getStatus() == Payment.Status.HELD)
              .orElse(false), "Not paid yet");
        b.setStatus(Booking.Status.IN_TRANSIT);
        bookings.save(b);
        live.convertAndSend("/topic/parcel/" + id, (Object) Map.of("status", "IN_TRANSIT"));
                email(b.getReceiverEmail(), "Your parcel is on the way", "Log in to DropMate with this email to track it.");
        email(b.getSender().getEmail(), "Your parcel was picked up", "Track it in DropMate.");
        return "IN_TRANSIT";
    }

    @PostMapping("/{id}/deliver")
    public String deliver(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
                          @RequestParam String otp) {
        Booking b = myDelivery(jwt, id);
        check(b.getStatus() == Booking.Status.IN_TRANSIT, "Wrong step");
        checkOtp(b, otp, b.getDeliveryOtp());        b.setStatus(Booking.Status.DELIVERED);
        bookings.save(b);
        payments.findByBookingId(id).ifPresent(p -> {
            p.setStatus(Payment.Status.RELEASED);
            payments.save(p);
        });
        live.convertAndSend("/topic/parcel/" + id, (Object) Map.of("status", "DELIVERED"));
                email(b.getReceiverEmail(), "Parcel delivered", "Your DropMate parcel was marked delivered.");
        email(b.getSender().getEmail(), "Parcel delivered", "Your DropMate parcel was marked delivered.");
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

    @PostMapping("/{id}/cancel")
    @Transactional(rollbackFor = Exception.class)
    public String cancel(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) throws Exception {
        Booking b = bookings.findById(id).orElseThrow();
        Long me = Long.valueOf(jwt.getSubject());
        check(me.equals(b.getSender().getId()) || me.equals(b.getTrip().getTraveler().getId()),
              "Not your booking");
        check(bookings.move(id, Booking.Status.BOOKED, Booking.Status.CANCELLED) == 1,
              "Too late to cancel");
        trips.release(b.getTrip().getId(), b.getWeightKg());
        String who = me.equals(b.getSender().getId()) ? "sender" : "traveler";
        b.setStatus(Booking.Status.CANCELLED);
        b.setCancelledBy(who);

        String refund = "";
        var p = payments.findByBookingId(id).orElse(null);
        if (p != null && p.getStatus() == Payment.Status.HELD) {
            p.setStatus(Payment.Status.REFUNDED);
            payments.save(p);
            new com.razorpay.RazorpayClient(key, secret).payments.refund(p.getRazorpayPaymentId());
            refund = " A refund to the sender has been started.";
        }

        var msg = new SimpleMailMessage();
        msg.setTo(b.getSender().getEmail(), b.getTrip().getTraveler().getEmail());
        msg.setSubject("DropMate booking " + id + " cancelled");
        msg.setText("Cancelled by the " + who + "." + refund);
        try {
            mail.send(msg);
        } catch (Exception e) {
            System.out.println("Cancel email failed: " + e.getMessage());
        }
            if (!refund.isEmpty()) {   // only paid bookings sent the receiver an OTP
            var note = new SimpleMailMessage();
            note.setTo(b.getReceiverEmail());
            note.setSubject("DropMate delivery cancelled");
            note.setText("This delivery was cancelled. Please ignore the OTP sent earlier.");
            try {
                mail.send(note);
            } catch (Exception e) {
                System.out.println("Receiver email failed: " + e.getMessage());
            }
        }
        return "CANCELLED";
    }
            @GetMapping("/mine")
    public java.util.List<Map<String, Object>> mine(@AuthenticationPrincipal Jwt jwt) {
        User me = users.findById(Long.valueOf(jwt.getSubject())).orElseThrow();
        var list = new java.util.ArrayList<Map<String, Object>>();
        for (Booking b : bookings.findBySender_IdOrTrip_Traveler_IdOrReceiverEmailIgnoreCaseOrderByIdDesc(
                me.getId(), me.getId(), me.getEmail())) {
            User s = b.getSender(), t = b.getTrip().getTraveler();
            String role = s.getId().equals(me.getId()) ? "sender"
                    : t.getId().equals(me.getId()) ? "traveler" : "receiver";
            String payment = payments.findByBookingId(b.getId())
                    .map(p -> p.getStatus().name()).orElse("CREATED");
            if (role.equals("receiver") && payment.equals("CREATED")) continue;

            var contacts = new java.util.ArrayList<String>();
            if (payment.equals("HELD")) {   // only while paid and not finished
                if (!role.equals("sender")) contacts.add(contact("Sender", s.getName(), s.getEmail(), s.getPhone()));
                if (!role.equals("traveler")) contacts.add(contact("Traveler", t.getName(), t.getEmail(), t.getPhone()));
                if (!role.equals("receiver")) contacts.add(contact("Receiver", b.getReceiverName(),
                        b.getReceiverEmail(), b.getReceiverPhone()));
            }
            Map<String, Object> m = new java.util.HashMap<>();
            m.put("id", b.getId());
            m.put("role", role);
            m.put("route", b.getTrip().getFromCity() + " → " + b.getTrip().getToCity());
            m.put("item", b.getItemDescription());
            m.put("status", b.getStatus());
            m.put("payment", payment);
            m.put("contacts", contacts);
            m.put("pickupOtp", role.equals("sender") ? b.getPickupOtp() : null);
            m.put("deliveryOtp", role.equals("receiver") && payment.equals("HELD") ? b.getDeliveryOtp() : null);
            m.put("cancelledBy", b.getCancelledBy());
                        m.put("amount", role.equals("receiver") ? null
                    : payments.findByBookingId(b.getId()).map(p -> p.getAmount()).orElse(null));
            m.put("rating", b.getRating());
            list.add(m);
        }
        return list;
    }

    private String contact(String label, String name, String email, String phone) {
        return label + ": " + (name == null ? "No name" : name) + " · " + email
                + " · " + (phone == null ? "no phone" : phone);
    }

    private void email(String to, String subject, String text) {
        if (to == null) return;
        var msg = new SimpleMailMessage();
        msg.setTo(to);
        msg.setSubject(subject);
        msg.setText(text);
        try {
            mail.send(msg);
        } catch (Exception e) {
            System.out.println("Email failed: " + e.getMessage());
        }
    }
        @PostMapping("/{id}/rate")
    public String rate(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id, @RequestParam int stars) {
        Booking b = bookings.findById(id).orElseThrow();
        check(b.getSender().getId().equals(Long.valueOf(jwt.getSubject()))
                && b.getStatus() == Booking.Status.DELIVERED
                && b.getRating() == null && stars >= 1 && stars <= 5, "Cannot rate");
        b.setRating(stars);
        bookings.save(b);
        return "RATED";
    }
    private Booking myDelivery(Jwt jwt, Long id) {
        Booking b = bookings.findById(id).orElseThrow();
        check(b.getTrip().getTraveler().getId().equals(Long.valueOf(jwt.getSubject())), "Not your trip");
        return b;
    }

    private String otp() {
        return String.valueOf(1000 + random.nextInt(9000));
    }
        private void checkOtp(Booking b, String given, String real) {
        int tries = b.getOtpTries() == null ? 0 : b.getOtpTries();
        check(tries < 5, "Too many wrong tries");
        if (!real.equals(given)) {
            b.setOtpTries(tries + 1);
            bookings.save(b);
            check(false, "Wrong OTP");
        }
        b.setOtpTries(0);
    }

    private void check(boolean ok, String message) {
        if (!ok) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}