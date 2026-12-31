package com.example.capitalcall.call;

import com.example.capitalcall.fund.Investor;
import java.math.BigDecimal;
import java.time.LocalDate;

/** Builds calls for tests in other packages, so production code there still can't. */
public final class CapitalCallFixture {

    private CapitalCallFixture() {
    }

    public static CapitalCall call(String amount) {
        return new CapitalCall(null, new BigDecimal(amount), LocalDate.of(2099, 1, 31));
    }

    public static void addShare(CapitalCall call, Investor investor, BigDecimal amount) {
        call.addShare(investor, amount);
    }
}
