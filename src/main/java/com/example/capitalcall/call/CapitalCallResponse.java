package com.example.capitalcall.call;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

record CapitalCallResponse(Long id, Long fundId, BigDecimal amount, LocalDate dueDate, List<Share> shares) {

    record Share(Long investorId, String investorName, BigDecimal amount) {
    }

    static CapitalCallResponse from(CapitalCall call) {
        List<Share> shares = call.getShares().stream()
                .map(share -> new Share(
                        share.getInvestor().getId(), share.getInvestor().getName(), share.getAmount()))
                .toList();
        return new CapitalCallResponse(
                call.getId(), call.getFund().getId(), call.getAmount(), call.getDueDate(), shares);
    }
}
