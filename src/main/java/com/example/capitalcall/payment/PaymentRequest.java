package com.example.capitalcall.payment;

import java.math.BigDecimal;

record PaymentRequest(Long investorId, BigDecimal amount, String reference) {
}
