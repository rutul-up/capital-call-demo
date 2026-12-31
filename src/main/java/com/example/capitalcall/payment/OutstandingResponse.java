package com.example.capitalcall.payment;

import java.math.BigDecimal;
import java.util.List;

record OutstandingResponse(Long capitalCallId, List<InvestorBalance> investors, Totals totals) {

    record InvestorBalance(
            Long investorId, String investorName, BigDecimal called, BigDecimal paid, BigDecimal outstanding) {
    }

    record Totals(BigDecimal called, BigDecimal paid, BigDecimal outstanding) {
    }
}
