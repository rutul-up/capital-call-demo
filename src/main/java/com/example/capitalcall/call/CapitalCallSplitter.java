package com.example.capitalcall.call;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.Map;
import java.util.TreeMap;
import org.springframework.stereotype.Component;

@Component
class CapitalCallSplitter {

    /**
     * Splits an amount in proportion to each investor's commitment. Shares are rounded down to the
     * cent, and leftover cents go to the largest commitment, with ties going to the lowest ID.
     *
     * @param commitments commitment by investor ID
     * @return share by investor ID, in ID order
     */
    Map<Long, BigDecimal> split(BigDecimal amount, Map<Long, BigDecimal> commitments) {
        BigDecimal totalCommitment = sum(commitments);

        Map<Long, BigDecimal> shares = new TreeMap<>();
        commitments.forEach((investorId, commitment) -> shares.put(investorId,
                amount.multiply(commitment).divide(totalCommitment, 2, RoundingMode.DOWN)));

        Long largestInvestorId = commitments.entrySet().stream()
                .min(Map.Entry.<Long, BigDecimal>comparingByValue(Comparator.reverseOrder())
                        .thenComparing(Map.Entry.comparingByKey()))
                .orElseThrow()
                .getKey();
        shares.merge(largestInvestorId, amount.subtract(sum(shares)), BigDecimal::add);
        return shares;
    }

    private static BigDecimal sum(Map<Long, BigDecimal> amounts) {
        return amounts.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
