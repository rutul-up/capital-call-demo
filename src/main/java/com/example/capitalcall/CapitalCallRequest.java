package com.example.capitalcall;

import java.math.BigDecimal;
import java.time.LocalDate;

record CapitalCallRequest(BigDecimal amount, LocalDate dueDate) {
}
