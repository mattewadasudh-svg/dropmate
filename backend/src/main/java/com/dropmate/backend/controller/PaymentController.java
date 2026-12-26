package com.dropmate.backend.controller;

import com.dropmate.backend.model.*;
import com.dropmate.backend.repository.*;
import com.razorpay.*;
import java.util.Map;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import com.dropmate.backend.model.Payment;
@RestController
@RequestMapping("/api/payments")
public class PaymentController {
    private final BookingRepository bookings;
    private final PaymentRepository payments;
    @Value("${razorpay.key}") private String key;
    @Value("${razorpay.secret}") private String secret;

    public PaymentController(BookingRepository bookings, PaymentRepository payments) {
        this.bookings = bookings;
        this.payments = payments;
    }

    @PostMapping("/order/{bookingId}")
    public Map<String, String> order(@AuthenticationPrincipal Jwt jwt,
                                     @PathVariable Long bookingId) throws Exception {
        Booking b = bookings.findById(bookingId).orElseThrow();
        Payment p = payments.findByBookingId(bookingId).orElseGet(Payment::new);
        check(b.getSender().getId().equals(Long.valueOf(jwt.getSubject()))
              && b.getStatus() == Booking.Status.BOOKED
              && p.getStatus() == Payment.Status.CREATED);

        p.setBooking(b);
        p.setAmount(b.getWeightKg().multiply(b.getTrip().getPricePerKg()));
        JSONObject req = new JSONObject();
        req.put("amount", p.getAmount().movePointRight(2).intValue()); // in paise
        req.put("currency", "INR");
        Order order = new RazorpayClient(key, secret).orders.create(req);
        p.setRazorpayOrderId(order.get("id"));
        payments.save(p);
        return Map.of("key", key, "orderId", p.getRazorpayOrderId());
    }

    @PostMapping("/verify/{bookingId}")
    public String verify(@PathVariable Long bookingId, @RequestParam String paymentId,
                         @RequestParam String signature) throws Exception {
        Payment p = payments.findByBookingId(bookingId).orElseThrow();
        JSONObject data = new JSONObject();
        data.put("razorpay_order_id", p.getRazorpayOrderId());
        data.put("razorpay_payment_id", paymentId);
        data.put("razorpay_signature", signature);
                check(p.getStatus() == Payment.Status.CREATED
              && p.getBooking().getStatus() == Booking.Status.BOOKED
              && Utils.verifyPaymentSignature(data, secret));
        p.setRazorpayPaymentId(paymentId);
        p.setStatus(Payment.Status.HELD);
        payments.save(p);
        return "PAYMENT HELD";
    }

    private void check(boolean ok) {
        if (!ok) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Payment not allowed");
    }
}

