package com.KejaPay.controller;

import com.KejaPay.dto.request.GenerateInvoicesRequest;
import com.KejaPay.dto.response.InvoiceResponse;
import com.KejaPay.dto.response.InvoiceSummaryResponse;
import com.KejaPay.dto.response.ReceiptResponse;
import com.KejaPay.enums.InvoiceStatus;
import com.KejaPay.service.InvoiceService;
import com.walter.toolkit.security_starter.response.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/invoices")
public class InvoiceController {

    private final InvoiceService invoiceService;

    public InvoiceController(InvoiceService invoiceService){
        this.invoiceService=invoiceService;
    }

    @PostMapping("/generate")
    public ResponseEntity<ApiResponse<List<InvoiceResponse>>>generateMonthlyInvoices(@Valid @RequestBody GenerateInvoicesRequest request){
        List<InvoiceResponse>generated=invoiceService.generateMonthlyInvoices(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Monthly invoices generated successfully",generated));
    }
    @GetMapping
    public ResponseEntity<ApiResponse<List<InvoiceResponse>>> getInvoices(
            @RequestParam(required = false) InvoiceStatus status,
            @RequestParam(required = false) String billingMonth) { // <--- ADDED: Optional YYYY-MM filter
        List<InvoiceResponse> invoices = invoiceService.getInvoices(status, billingMonth);
        return ResponseEntity.ok(ApiResponse.success("Invoices fetched successfully", invoices));
    }

    // <--- ADDED: Landlord dashboard financial summary
    @GetMapping("/summary")
    public ResponseEntity<ApiResponse<InvoiceSummaryResponse>> getSummary() {
        return ResponseEntity.ok(ApiResponse.success("Invoice summary fetched successfully", invoiceService.getLandlordSummary()));
    }

    // <--- ADDED: Single invoice lookup
    @GetMapping("/{invoiceId}")
    public ResponseEntity<ApiResponse<InvoiceResponse>> getInvoiceById(@PathVariable Long invoiceId) {
        return ResponseEntity.ok(ApiResponse.success("Invoice fetched successfully", invoiceService.getInvoiceById(invoiceId)));
    }

    @GetMapping("/{invoiceId}/receipt")
    public ResponseEntity<ApiResponse<ReceiptResponse>> getReceipt(@PathVariable Long invoiceId) {
        ReceiptResponse receipt = invoiceService.getReceipt(invoiceId);
        return ResponseEntity.ok(ApiResponse.success("Receipt retrieved successfully", receipt));
    }
}