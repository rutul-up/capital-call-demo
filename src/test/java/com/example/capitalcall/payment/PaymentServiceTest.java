package com.example.capitalcall.payment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.example.capitalcall.call.CapitalCall;
import com.example.capitalcall.call.CapitalCallFixture;
import com.example.capitalcall.call.CapitalCallRepository;
import com.example.capitalcall.fund.Investor;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.web.server.ResponseStatusException;

/**
 * Rounding rule: payments are never rounded. An amount with a fraction of a cent is rejected.
 *
 * <p>Call 10 asks investor 1 for 100.00 and investor 2 for 50.00.
 */
class PaymentServiceTest {

    private static final long CALL_ID = 10;

    private final CapitalCallRepository capitalCalls = mock(CapitalCallRepository.class);
    private final PaymentRepository payments = mock(PaymentRepository.class);
    private final PaymentService service = new PaymentService(capitalCalls, payments);

    private final List<Payment> saved = new ArrayList<>();

    @BeforeEach
    void setUp() {
        CapitalCall call = CapitalCallFixture.call("150.00");
        CapitalCallFixture.addShare(call, investor(1, "First"), new BigDecimal("100.00"));
        CapitalCallFixture.addShare(call, investor(2, "Second"), new BigDecimal("50.00"));
        when(capitalCalls.findById(CALL_ID)).thenReturn(Optional.of(call));
        when(capitalCalls.findWithLockById(CALL_ID)).thenReturn(Optional.of(call));

        when(payments.save(any())).thenAnswer(invocation -> {
            saved.add(invocation.getArgument(0));
            return invocation.getArgument(0);
        });
        when(payments.findByCapitalCallId(CALL_ID)).thenReturn(saved);
        when(payments.findByCapitalCallIdAndReference(eq(CALL_ID), anyString()))
                .thenAnswer(invocation -> saved.stream()
                        .filter(payment -> payment.getReference().equals(invocation.getArgument(1)))
                        .findFirst());
    }

    @Test
    void acceptsPartialPaymentsUpToTheExactShare() {
        assertThat(pay(1L, "60.00", "A").created()).isTrue();
        assertThat(pay(1L, "39.99", "B").created()).isTrue();
        assertThat(pay(1L, "0.01", "C").created()).isTrue();

        assertThat(saved).extracting(Payment::getAmount).containsExactly(
                new BigDecimal("60.00"), new BigDecimal("39.99"), new BigDecimal("0.01"));
    }

    @Test
    void rejectsAPaymentOneCentOverTheRemainder() {
        pay(1L, "60.00", "A");

        assertRejected(422, 1L, "40.01", "B");
        assertThat(saved).hasSize(1);
    }

    @Test
    void repeatedReferenceReturnsTheOriginalPayment() {
        // The share is already fully paid, so this must not be treated as an overpayment.
        pay(1L, "100.00", "A");

        PaymentService.Result repeat = pay(1L, "100.0", "A");

        assertThat(repeat.created()).isFalse();
        assertThat(repeat.payment().amount()).isEqualByComparingTo("100.00");
        assertThat(saved).hasSize(1);
    }

    @ParameterizedTest
    @CsvSource({"2, 10.00", "1, 10.01"})
    void rejectsAReusedReferenceWithDifferentDetails(Long investorId, String amount) {
        pay(1L, "10.00", "A");

        assertRejected(409, investorId, amount, "A");
        assertThat(saved).hasSize(1);
    }

    @Test
    void rejectsAnUnknownCall() {
        assertThatExceptionOfType(ResponseStatusException.class)
                .isThrownBy(() -> service.record(999, new PaymentRequest(1L, BigDecimal.ONE, "A")))
                .satisfies(e -> assertThat(e.getStatusCode().value()).isEqualTo(404));
    }

    @Test
    void rejectsAnInvestorNotInTheCall() {
        assertRejected(404, 3L, "10.00", "A");
    }

    @ParameterizedTest
    @ValueSource(strings = {"0.00", "-0.01", "0.001", "10.005"})
    void rejectsInvalidAmountsWithoutRounding(String amount) {
        assertRejected(400, 1L, amount, "A");
    }

    @Test
    void rejectsMissingOrUnusableFields() {
        assertRejected(400, null, "10.00", "A");
        assertRejected(400, 1L, null, "A");
        assertRejected(400, 1L, "10.00", null);
        assertRejected(400, 1L, "10.00", " ");
        assertRejected(400, 1L, "10.00", "x".repeat(256));
    }

    @Test
    void showsCalledPaidAndOutstandingPerInvestorWithTotals() {
        pay(1L, "60.00", "A");
        pay(1L, "15.50", "B");

        OutstandingResponse outstanding = service.outstanding(CALL_ID);

        assertThat(outstanding.investors()).containsExactly(
                new OutstandingResponse.InvestorBalance(1L, "First",
                        new BigDecimal("100.00"), new BigDecimal("75.50"), new BigDecimal("24.50")),
                new OutstandingResponse.InvestorBalance(2L, "Second",
                        new BigDecimal("50.00"), new BigDecimal("0.00"), new BigDecimal("50.00")));
        assertThat(outstanding.totals()).isEqualTo(new OutstandingResponse.Totals(
                new BigDecimal("150.00"), new BigDecimal("75.50"), new BigDecimal("74.50")));
    }

    private PaymentService.Result pay(Long investorId, String amount, String reference) {
        return service.record(CALL_ID, request(investorId, amount, reference));
    }

    private void assertRejected(int status, Long investorId, String amount, String reference) {
        assertThatExceptionOfType(ResponseStatusException.class)
                .isThrownBy(() -> pay(investorId, amount, reference))
                .satisfies(e -> assertThat(e.getStatusCode().value()).isEqualTo(status));
    }

    private static PaymentRequest request(Long investorId, String amount, String reference) {
        return new PaymentRequest(investorId, amount == null ? null : new BigDecimal(amount), reference);
    }

    private static Investor investor(long id, String name) {
        Investor investor = mock(Investor.class);
        when(investor.getId()).thenReturn(id);
        when(investor.getName()).thenReturn(name);
        return investor;
    }
}
