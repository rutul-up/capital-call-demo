package com.example.capitalcall.call;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
class CapitalCallValidator {

    /** Due dates follow the New York business day, whatever time zone the server runs in. */
    private static final ZoneId BUSINESS_ZONE = ZoneId.of("America/New_York");

    private final Clock clock;

    CapitalCallValidator(Clock clock) {
        this.clock = clock.withZone(BUSINESS_ZONE);
    }

    void validate(CapitalCallRequest request) {
        BigDecimal amount = request.amount();
        require(amount != null, "Amount is required");
        require(amount.signum() > 0, "Amount must be greater than zero");
        require(amount.scale() <= 2, "Amount must have at most two decimal places");

        LocalDate dueDate = request.dueDate();
        require(dueDate != null, "Due date is required");
        require(!dueDate.isBefore(LocalDate.now(clock)), "Due date must not be in the past");
    }

    private static void require(boolean valid, String message) {
        if (!valid) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
        }
    }
}
