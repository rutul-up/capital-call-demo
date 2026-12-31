package com.example.capitalcall.call;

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

    private final CapitalCallValidator validator = validatorAt(Instant.parse("2026-06-15T12:00:00Z"));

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

    /** The server clock is in UTC, where the next day has already started. */
    @ParameterizedTest
    @CsvSource({
        "2026-06-16T00:30:00Z, 2026-06-15", // 8:30 PM in New York, summer time
        "2026-06-16T03:59:59Z, 2026-06-15", // one second before midnight, summer time
        "2026-12-31T04:59:59Z, 2026-12-30"  // one second before midnight, winter time
    })
    void acceptsADueDateOfTodayInNewYorkUntilMidnightThere(Instant now, LocalDate dueDate) {
        assertThatCode(() -> validatorAt(now).validate(new CapitalCallRequest(AMOUNT, dueDate)))
                .doesNotThrowAnyException();
    }

    @ParameterizedTest
    @CsvSource({
        "2026-06-16T04:00:00Z, 2026-06-15", // midnight in New York, summer time
        "2026-12-31T05:00:00Z, 2026-12-30"  // midnight in New York, winter time
    })
    void rejectsYesterdaysDueDateFromMidnightInNewYork(Instant now, LocalDate dueDate) {
        expectBadRequest(validatorAt(now), AMOUNT, dueDate, "Due date must not be in the past");
    }

    @Test
    void rejectsAMissingDueDate() {
        expectBadRequest(AMOUNT, null, "Due date is required");
    }

    private static CapitalCallValidator validatorAt(Instant now) {
        return new CapitalCallValidator(Clock.fixed(now, ZoneOffset.UTC));
    }

    private void validate(BigDecimal amount, LocalDate dueDate) {
        validator.validate(new CapitalCallRequest(amount, dueDate));
    }

    private void expectBadRequest(BigDecimal amount, LocalDate dueDate, String message) {
        expectBadRequest(validator, amount, dueDate, message);
    }

    private static void expectBadRequest(
            CapitalCallValidator validator, BigDecimal amount, LocalDate dueDate, String message) {
        assertThatExceptionOfType(ResponseStatusException.class)
                .isThrownBy(() -> validator.validate(new CapitalCallRequest(amount, dueDate)))
                .satisfies(e -> {
                    assertThat(e.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
                    assertThat(e.getReason()).isEqualTo(message);
                });
    }
}
