package com._projects.registration.controller.core;

import com._projects.registration.service.core.PaymentService;
import com.stripe.exception.SignatureVerificationException;
import com.stripe.model.Event;
import com.stripe.model.EventDataObjectDeserializer;
import com.stripe.model.StripeObject;
import com.stripe.model.checkout.Session;
import com.stripe.net.Webhook;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import jakarta.servlet.http.HttpServletRequest;

@RestController
@RequestMapping("${api.prefix}/payment/webhook")
@RequiredArgsConstructor
@Slf4j
public class PaymentWebhookController {
    
    private final PaymentService paymentService;
    
    @Value("${stripe.webhook.secret}")
    private String webhookSecret;

    @PostMapping("/stripe")
    public ResponseEntity<String> handleStripeWebhook(
            @RequestBody String payload,
            @RequestHeader("Stripe-Signature") String sigHeader,
            HttpServletRequest request) {
        
        log.info("Received Stripe webhook - Signature: {}", sigHeader);
        
        try {
            // Verify the signature
            Event event = Webhook.constructEvent(payload, sigHeader, webhookSecret);
            log.info("Verified Stripe webhook - Event Type: {}, Event ID: {}", event.getType(), event.getId());
            
            // Handle the event
            if ("checkout.session.completed".equals(event.getType())) {
                EventDataObjectDeserializer dataObjectDeserializer = event.getDataObjectDeserializer();
                StripeObject stripeObject = dataObjectDeserializer.getObject().orElse(null);
                
                if (stripeObject instanceof Session) {
                    Session session = (Session) stripeObject;
                    String sessionId = session.getId();
                    log.info("Processing payment for session ID: {}", sessionId);
                    paymentService.handlePaymentSuccess(sessionId);
                } else {
                    log.warn("Unexpected Stripe object type: {}", stripeObject != null ? stripeObject.getClass().getName() : "null");
                    return ResponseEntity.badRequest().body("Invalid event data");
                }
            } else {
                log.info("Unhandled event type: {}", event.getType());
            }
            
            return ResponseEntity.ok("Webhook processed successfully");
        } catch (SignatureVerificationException e) {
            log.error("Invalid Stripe webhook signature", e);
            return ResponseEntity.badRequest().body("Invalid signature");
        } catch (Exception e) {
            log.error("Error processing Stripe webhook", e);
            return ResponseEntity.internalServerError().body("Error processing webhook");
        }
    }
}