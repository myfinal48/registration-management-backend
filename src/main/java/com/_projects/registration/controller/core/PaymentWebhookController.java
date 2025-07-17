package com._projects.registration.controller.core;

import com._projects.registration.service.core.PaymentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("${api.prefix}/payment/webhook")
@RequiredArgsConstructor
public class PaymentWebhookController {
    
    private final PaymentService paymentService;

    @PostMapping("/stripe")
    public ResponseEntity<String> handleStripeWebhook(@RequestParam String session_id) {
        paymentService.handlePaymentSuccess(session_id);
        return ResponseEntity.ok("Payment processed");
    }
}