package com._projects.registration.controller.core;

import com._projects.registration.service.core.PaymentService;
import com._projects.registration.dto.core.PaymentDTO;
import com._projects.registration.dto.core.PaymentDetailDTO;
import java.util.List;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import com._projects.registration.model.security.User;
import jakarta.validation.constraints.Min;

@RestController
@RequestMapping("${api.prefix}/payment")
@RequiredArgsConstructor
@PreAuthorize("hasRole('CANDIDATE')")
@Tag(name = "Payment", description = "Payment management endpoints")
@SecurityRequirement(name = "bearerAuth")
public class PaymentController {
    
    private final PaymentService paymentService;

    @PostMapping("/create-session")
    @Operation(summary = "Create payment session", description = "Creates a Stripe payment session for registration fee")
    @ApiResponse(responseCode = "200", description = "Payment session URL created successfully")
    @ApiResponse(responseCode = "404", description = "Application not found")
    @ApiResponse(responseCode = "500", description = "Payment session creation failed")
    public ResponseEntity<String> createPaymentSession(
            @Parameter(hidden = true) @AuthenticationPrincipal User user) {
        String sessionUrl = paymentService.createPaymentSession(user.getId());
        return ResponseEntity.ok(sessionUrl);
    }

    @GetMapping("/status")
    @Operation(summary = "Get payment status", description = "Gets the payment status as string (completed/pending/not_paid)")
    @ApiResponse(responseCode = "200", description = "Payment status retrieved successfully")
    public ResponseEntity<String> getPaymentStatus(
            @Parameter(hidden = true) @AuthenticationPrincipal User user) {
        try {
            PaymentDTO payment = paymentService.getPaymentByUserId(user.getId());
            String status = payment.getStatus();
            
            // Handle legacy boolean string statuses
            if ("true".equals(status)) {
                status = "completed";
            } else if ("false".equals(status)) {
                status = "pending";
            }
            // Status is now already in lowercase from enum conversion
            
            System.out.println("Payment status for user " + user.getId() + ": " + status);
            return ResponseEntity.ok(status);
        } catch (Exception e) {
            System.out.println("No payment found for user " + user.getId() + ": " + e.getMessage());
            return ResponseEntity.ok("not_paid");
        }
    }
    
    @GetMapping("/status/boolean")
    @Operation(summary = "Get payment completion status", description = "Checks if payment has been completed for the user in the current session")
    @ApiResponse(responseCode = "200", description = "Payment completion status retrieved successfully")
    public ResponseEntity<Boolean> getPaymentCompletionStatus(
            @Parameter(hidden = true) @AuthenticationPrincipal User user) {
        boolean completed = paymentService.isPaymentCompleted(user.getId());
        return ResponseEntity.ok(completed);
    }
    
    @GetMapping("/status/session/{sessionId}")
    @Operation(summary = "Get payment status for specific session", description = "Checks if payment has been completed for the user in a specific session")
    @ApiResponse(responseCode = "200", description = "Payment status retrieved successfully")
    public ResponseEntity<Boolean> getPaymentStatusForSession(
            @PathVariable Long sessionId,
            @Parameter(hidden = true) @AuthenticationPrincipal User user) {
        boolean completed = paymentService.isPaymentCompletedForSession(user.getId(), sessionId);
        return ResponseEntity.ok(completed);
    }

    @GetMapping("/current")
    @Operation(summary = "Get current user's payment", description = "Retrieves payment information for the current user")
    @ApiResponse(responseCode = "200", description = "Payment information retrieved")
    @ApiResponse(responseCode = "404", description = "No payment found")
    public ResponseEntity<PaymentDTO> getCurrentPayment(
            @Parameter(hidden = true) @AuthenticationPrincipal User user) {
        return ResponseEntity.ok(paymentService.getPaymentByUserId(user.getId()));
    }

    @PostMapping("/create-session/{amount}")
    @Operation(summary = "Create payment session with custom amount", description = "Creates a Stripe payment session with specified amount")
    @ApiResponse(responseCode = "200", description = "Payment session URL created successfully")
    public ResponseEntity<String> createPaymentSessionWithAmount(
            @PathVariable @Min(5000) Long amount,
            @Parameter(hidden = true) @AuthenticationPrincipal User user) {
        String sessionUrl = paymentService.createPaymentSessionWithAmount(user.getId(), amount);
        return ResponseEntity.ok(sessionUrl);
    }
    
    @PostMapping("/create-session/{amount}/session/{sessionId}")
    @Operation(summary = "Create payment session for specific session", description = "Creates a Stripe payment session with specified amount for a specific session")
    @ApiResponse(responseCode = "200", description = "Payment session URL created successfully")
    @ApiResponse(responseCode = "404", description = "Session not found")
    @ApiResponse(responseCode = "409", description = "Payment already exists for this session")
    public ResponseEntity<String> createPaymentSessionForSpecificSession(
            @PathVariable @Min(5000) Long amount,
            @PathVariable Long sessionId,
            @Parameter(hidden = true) @AuthenticationPrincipal User user) {
        String sessionUrl = paymentService.createPaymentSessionWithAmount(user.getId(), amount, sessionId);
        return ResponseEntity.ok(sessionUrl);
    }

    @GetMapping("/registration-fee")
    @Operation(summary = "Get registration fee", description = "Gets the registration fee amount for the current user's session")
    @ApiResponse(responseCode = "200", description = "Registration fee retrieved successfully")
    public ResponseEntity<Long> getRegistrationFee(
            @Parameter(hidden = true) @AuthenticationPrincipal User user) {
        Long fee = paymentService.getSessionRegistrationFee(user.getId());
        return ResponseEntity.ok(fee);
    }
    
    @GetMapping("/history")
    @Operation(summary = "Get payment history", description = "Gets all payment information for the current user")
    @ApiResponse(responseCode = "200", description = "Payment history retrieved successfully")
    @ApiResponse(responseCode = "404", description = "Application not found")
    public ResponseEntity<List<PaymentDTO>> getPaymentHistory(
            @Parameter(hidden = true) @AuthenticationPrincipal User user) {
        return ResponseEntity.ok(paymentService.getAllPaymentsByUserId(user.getId()));
    }

    
    @GetMapping("/{id}/detail")
    @Operation(summary = "Get detailed payment by ID", description = "Gets payment information with user details by payment ID")
    @ApiResponse(responseCode = "200", description = "Payment information with user details retrieved successfully")
    @ApiResponse(responseCode = "404", description = "Payment not found")
    public ResponseEntity<PaymentDetailDTO> getPaymentDetailById(@PathVariable Long id) {
        return ResponseEntity.ok(paymentService.getPaymentDetailById(id));
    }
}