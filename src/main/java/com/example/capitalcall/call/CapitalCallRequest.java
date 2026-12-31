package com.example.capitalcall.call;

import java.math.BigDecimal;
import java.time.LocalDate;

record CapitalCallRequest(BigDecimal amount, LocalDate dueDate) {
}
