package com.example.capitalcall;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** Amounts are never rounded: anything with more than two decimal places is rejected. */
class CapitalCallValidatorTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 6, 15);
    private static final BigDecimal AMOUNT = new BigDecimal("100.00");

    private final CapitalCallValidator validator = new CapitalCallValidator(
            Clock.fixed(Instant.parse("2026-06-15T12:00:00Z"), ZoneOffset.UTC));

    @ParameterizedTest
    @ValueSource(strings = {"0.01", "100", "100.5", "1E+3"})
    void acceptsPositiveAmountsWithUpToTwoDecimalPlaces(String amount) {
        assertThatCode(() -> validate(new BigDecimal(amount), TODAY)).doesNotThrowAnyException();
    }

    @ParameterizedTest
    @CsvSource({
        "0, Amount must be greater than zero",
        "-0.01, Amount must be greater than zero",
        "100.001, Amount must have at most two decimal places",
        "100.000, Amount must have at most two decimal places"
    })
    void rejectsInvalidAmounts(String amount, String message) {
        expectBadRequest(new BigDecimal(amount), TODAY, message);
    }

    @Test
    void rejectsAMissingAmount() {
        expectBadRequest(null, TODAY, "Amount is required");
    }

    @Test
    void acceptsADueDateOfToday() {
        assertThatCode(() -> validate(AMOUNT, TODAY)).doesNotThrowAnyException();
    }

    @Test
    void rejectsAPastDueDate() {
        expectBadRequest(AMOUNT, TODAY.minusDays(1), "Due date must not be in the past");
    }

    @Test
    void rejectsAMissingDueDate() {
        expectBadRequest(AMOUNT, null, "Due date is required");
    }

    private void validate(BigDecimal amount, LocalDate dueDate) {
        validator.validate(new CapitalCallRequest(amount, dueDate));
    }

    private void expectBadRequest(BigDecimal amount, LocalDate dueDate, String message) {
        assertThatExceptionOfType(ResponseStatusException.class)
                .isThrownBy(() -> validate(amount, dueDate))
                .satisfies(e -> {
                    assertThat(e.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
                    assertThat(e.getReason()).isEqualTo(message);
                });
    }
}
