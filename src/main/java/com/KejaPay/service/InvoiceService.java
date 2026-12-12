package com.KejaPay.service;

import com.KejaPay.dto.request.GenerateInvoicesRequest;
import com.KejaPay.dto.response.InvoiceResponse;
import com.KejaPay.dto.response.InvoiceSummaryResponse;
import com.KejaPay.dto.response.ReceiptResponse;
import com.KejaPay.enums.InvoiceStatus;

import java.util.List;

public interface InvoiceService {
    List<InvoiceResponse> generateMonthlyInvoices(GenerateInvoicesRequest request);
    List<InvoiceResponse> getInvoices(InvoiceStatus status, String billingMonth); // <--- CHANGED: Added optional billingMonth filter
    InvoiceResponse getInvoiceById(Long invoiceId); // <--- ADDED: GET /api/invoices/{id}
    ReceiptResponse getReceipt(Long invoiceId);
    InvoiceSummaryResponse getLandlordSummary();
}
