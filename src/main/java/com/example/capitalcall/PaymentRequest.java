package com.example.capitalcall;

import java.math.BigDecimal;

record PaymentRequest(Long investorId, BigDecimal amount, String reference) {
}
