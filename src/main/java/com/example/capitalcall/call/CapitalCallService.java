package com.example.capitalcall.call;

import com.example.capitalcall.fund.Fund;
import com.example.capitalcall.fund.FundRepository;
import com.example.capitalcall.fund.Investor;
import java.math.BigDecimal;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
class CapitalCallService {

    private final FundRepository funds;
    private final CapitalCallRepository capitalCalls;
    private final CapitalCallSplitter splitter;
    private final CapitalCallValidator validator;

    CapitalCallService(FundRepository funds, CapitalCallRepository capitalCalls, CapitalCallSplitter splitter,
            CapitalCallValidator validator) {
        this.funds = funds;
        this.capitalCalls = capitalCalls;
        this.splitter = splitter;
        this.validator = validator;
    }

    @Transactional
    public CapitalCallResponse create(long fundId, CapitalCallRequest request) {
        validator.validate(request);
        Fund fund = lockFund(fundId);
        Map<Long, Investor> investors = fund.getInvestors().stream()
                .collect(Collectors.toMap(Investor::getId, Function.identity()));
        Map<Long, BigDecimal> commitments = investors.values().stream()
                .collect(Collectors.toMap(Investor::getId, Investor::getCommitment));
        requireWithinCommitments(fundId, request.amount(), commitments);

        CapitalCall call = new CapitalCall(fund, request.amount(), request.dueDate());
        splitter.split(request.amount(), commitments)
                .forEach((investorId, share) -> call.addShare(investors.get(investorId), share));
        return CapitalCallResponse.from(capitalCalls.save(call));
    }

    @Transactional(readOnly = true)
    public CapitalCallResponse get(long id) {
        return capitalCalls.findById(id)
                .map(CapitalCallResponse::from)
                .orElseThrow(() -> notFound("Capital call", id));
    }

    /** Without the lock, two calls at once could each fit the commitments but exceed them together. */
    private Fund lockFund(long fundId) {
        try {
            return funds.findByIdForUpdate(fundId).orElseThrow(() -> notFound("Fund", fundId));
        } catch (PessimisticLockingFailureException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Another capital call is being created for fund " + fundId + ", try again", e);
        }
    }

    private void requireWithinCommitments(long fundId, BigDecimal amount, Map<Long, BigDecimal> commitments) {
        BigDecimal totalCommitment = commitments.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        if (amount.compareTo(totalCommitment.subtract(capitalCalls.totalCalled(fundId))) > 0) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_CONTENT,
                    "Total calls would exceed the fund's commitments of " + totalCommitment.toPlainString());
        }
    }

    private static ResponseStatusException notFound(String what, long id) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, what + " " + id + " not found");
    }
}
