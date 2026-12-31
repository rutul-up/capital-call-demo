package com.example.capitalcall.payment;

import com.example.capitalcall.call.CapitalCall;
import com.example.capitalcall.call.CapitalCallRepository;
import com.example.capitalcall.call.CapitalCallShare;
import com.example.capitalcall.fund.Investor;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
class PaymentService {

    private static final BigDecimal ZERO = new BigDecimal("0.00");

    private final CapitalCallRepository capitalCalls;
    private final PaymentRepository payments;

    PaymentService(CapitalCallRepository capitalCalls, PaymentRepository payments) {
        this.capitalCalls = capitalCalls;
        this.payments = payments;
    }

    /** The recorded payment, and whether this request created it or repeated an earlier reference. */
    record Result(PaymentResponse payment, boolean created) {
    }

    @Transactional
    public Result record(long callId, PaymentRequest request) {
        validate(request);
        CapitalCall call = capitalCalls.findWithLockById(callId).orElseThrow(() -> callNotFound(callId));

        // Checked before the balance, so repeating a payment that settled the share is not an overpayment.
        Optional<Payment> existing = payments.findByCapitalCallIdAndReference(callId, request.reference());
        if (existing.isPresent()) {
            return repeated(existing.get(), request);
        }

        CapitalCallShare share = call.getShares().stream()
                .filter(candidate -> candidate.getInvestor().getId().equals(request.investorId()))
                .findFirst()
                .orElseThrow(() -> error(HttpStatus.NOT_FOUND,
                        "Investor " + request.investorId() + " is not part of capital call " + callId));
        BigDecimal outstanding = balance(share, payments.findByCapitalCallId(callId)).outstanding();
        if (request.amount().compareTo(outstanding) > 0) {
            throw error(HttpStatus.UNPROCESSABLE_CONTENT,
                    "Payment exceeds the outstanding amount of " + outstanding);
        }

        Payment payment = payments.save(
                new Payment(call, share.getInvestor(), request.amount(), request.reference()));
        return new Result(PaymentResponse.from(payment), true);
    }

    @Transactional(readOnly = true)
    public OutstandingResponse outstanding(long callId) {
        CapitalCall call = capitalCalls.findById(callId).orElseThrow(() -> callNotFound(callId));
        List<Payment> received = payments.findByCapitalCallId(callId);
        List<OutstandingResponse.InvestorBalance> balances = call.getShares().stream()
                .map(share -> balance(share, received))
                .toList();
        return new OutstandingResponse(callId, balances, new OutstandingResponse.Totals(
                sum(balances, OutstandingResponse.InvestorBalance::called),
                sum(balances, OutstandingResponse.InvestorBalance::paid),
                sum(balances, OutstandingResponse.InvestorBalance::outstanding)));
    }

    private static void validate(PaymentRequest request) {
        if (request.investorId() == null) {
            throw error(HttpStatus.BAD_REQUEST, "Investor ID is required");
        }
        BigDecimal amount = request.amount();
        if (amount == null || amount.signum() <= 0 || amount.stripTrailingZeros().scale() > 2) {
            throw error(HttpStatus.BAD_REQUEST,
                    "Amount must be greater than zero, with no more than two decimal places");
        }
        String reference = request.reference();
        if (reference == null || reference.isBlank() || reference.length() > Payment.MAX_REFERENCE_LENGTH) {
            throw error(HttpStatus.BAD_REQUEST,
                    "Reference is required, with no more than " + Payment.MAX_REFERENCE_LENGTH + " characters");
        }
    }

    private static Result repeated(Payment original, PaymentRequest request) {
        if (!original.getInvestor().getId().equals(request.investorId())
                || original.getAmount().compareTo(request.amount()) != 0) {
            throw error(HttpStatus.CONFLICT,
                    "Reference " + request.reference() + " was already used for a different payment");
        }
        return new Result(PaymentResponse.from(original), false);
    }

    private static OutstandingResponse.InvestorBalance balance(CapitalCallShare share, List<Payment> received) {
        Investor investor = share.getInvestor();
        BigDecimal paid = sum(received.stream()
                .filter(payment -> payment.getInvestor().getId().equals(investor.getId()))
                .toList(), Payment::getAmount);
        return new OutstandingResponse.InvestorBalance(investor.getId(), investor.getName(),
                share.getAmount(), paid, share.getAmount().subtract(paid));
    }

    private static <T> BigDecimal sum(List<T> items, Function<T, BigDecimal> amount) {
        return items.stream().map(amount).reduce(ZERO, BigDecimal::add);
    }

    private static ResponseStatusException callNotFound(long id) {
        return error(HttpStatus.NOT_FOUND, "Capital call " + id + " not found");
    }

    private static ResponseStatusException error(HttpStatus status, String reason) {
        return new ResponseStatusException(status, reason);
    }
}
