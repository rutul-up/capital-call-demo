package com.example.capitalcall;

import java.math.BigDecimal;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
class CapitalCallService {

    private final FundRepository funds;
    private final CapitalCallRepository capitalCalls;
    private final CapitalCallSplitter splitter;

    CapitalCallService(FundRepository funds, CapitalCallRepository capitalCalls, CapitalCallSplitter splitter) {
        this.funds = funds;
        this.capitalCalls = capitalCalls;
        this.splitter = splitter;
    }

    @Transactional
    public CapitalCallResponse create(long fundId, CapitalCallRequest request) {
        Fund fund = funds.findById(fundId).orElseThrow(() -> notFound("Fund", fundId));
        Map<Long, Investor> investors = fund.getInvestors().stream()
                .collect(Collectors.toMap(Investor::getId, Function.identity()));
        Map<Long, BigDecimal> commitments = investors.values().stream()
                .collect(Collectors.toMap(Investor::getId, Investor::getCommitment));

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

    private static ResponseStatusException notFound(String what, long id) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, what + " " + id + " not found");
    }
}
