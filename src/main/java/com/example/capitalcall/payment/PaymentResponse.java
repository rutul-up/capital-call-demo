package com.example.capitalcall.payment;

import java.math.BigDecimal;

record PaymentResponse(Long id, Long capitalCallId, Long investorId, BigDecimal amount, String reference) {

    static PaymentResponse from(Payment payment) {
        return new PaymentResponse(payment.getId(), payment.getCapitalCall().getId(),
                payment.getInvestor().getId(), payment.getAmount(), payment.getReference());
    }
}
