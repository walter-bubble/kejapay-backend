package com.KejaPay.controller;

import com.KejaPay.dto.request.PayInvoiceRequest;
import com.KejaPay.service.PaymentService;
import com.PaymentKit.config.core.PaymentResponse;
import com.walter.toolkit.security_starter.response.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService){
        this.paymentService=paymentService;
    }

    @PostMapping("/pay-invoice")
    public ResponseEntity<ApiResponse<PaymentResponse>>payInvoice(@Valid @RequestBody PayInvoiceRequest request){
        PaymentResponse response=paymentService.initiateRentPayment(request);
        return ResponseEntity.ok(ApiResponse.success("M-pesa STK push sent.Enter your pin to complete payment.",response));
    }
    @GetMapping("/{referenceId}/status")
    public ResponseEntity<ApiResponse<PaymentResponse>> getPaymentStatus(@PathVariable String referenceId) {
        PaymentResponse response = paymentService.checkPaymentStatus(referenceId);
        return ResponseEntity.ok(ApiResponse.success("Payment status retrieved", response));
    }
}
