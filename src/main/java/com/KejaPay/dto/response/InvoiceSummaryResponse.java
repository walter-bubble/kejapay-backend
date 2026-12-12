package com.KejaPay.dto.response;

import java.math.BigDecimal;

public record InvoiceSummaryResponse(
        BigDecimal totalCollected,
        BigDecimal totalOutstanding,
        BigDecimal totalOverdue,
        Long paidCount,
        Long unpaidCount,
        Long overdueCount
) {
}
