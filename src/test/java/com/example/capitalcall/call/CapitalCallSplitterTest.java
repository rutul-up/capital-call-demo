package com.example.capitalcall.call;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Rounding rule: every share is rounded down to the cent, then all leftover cents go to the
 * investor with the largest commitment, or to the lowest investor ID when commitments tie.
 */
class CapitalCallSplitterTest {

    private final CapitalCallSplitter splitter = new CapitalCallSplitter();

    @Test
    void splitsInProportionToCommitment() {
        assertThat(split("1000.00", commitments(1, "500000.00", 2, "300000.00", 3, "200000.00")))
                .containsExactlyInAnyOrderEntriesOf(commitments(1, "500.00", 2, "300.00", 3, "200.00"));
    }

    @Test
    void roundsEachShareDownToTheCent() {
        // Exact shares are 0.0685..., 0.0457... and 0.0457...; half-up would give 0.05 for the last two.
        assertThat(split("0.16", commitments(1, "3.00", 2, "2.00", 3, "2.00")))
                .containsEntry(2L, new BigDecimal("0.04"))
                .containsEntry(3L, new BigDecimal("0.04"));
    }

    @Test
    void givesAllLeftoverCentsToTheLargestCommitment() {
        // Rounded down: 0.01, 0.01, 0.02 and 0.01, leaving 3 cents for investor 3.
        assertThat(split("0.08", commitments(1, "10.00", 2, "10.00", 3, "15.00", 4, "10.00")))
                .containsExactlyInAnyOrderEntriesOf(
                        commitments(1, "0.01", 2, "0.01", 3, "0.05", 4, "0.01"));
    }

    @Test
    void breaksTiesByLowestInvestorId() {
        // Investors 2 and 3 tie and are listed out of ID order; 1 cent is left over.
        assertThat(split("0.05", commitments(3, "50.00", 1, "10.00", 2, "50.00")))
                .containsExactlyInAnyOrderEntriesOf(commitments(1, "0.00", 2, "0.03", 3, "0.02"));
    }

    @ParameterizedTest
    @CsvSource({
        "0.01, 1.00, 1.00, 1.00",
        "0.02, 1.00, 1.00, 1.00",
        "100.00, 1.00, 1.00, 1.00",
        "1000000.01, 7000000.00, 11000000.00, 13000000.00",
        "999999.99, 0.01, 33333333.33, 66666666.67",
        "12345678901234.57, 99999999999999.99, 1.00, 3.00"
    })
    void sharesAlwaysAddUpToTheCallAmount(String amount, String first, String second, String third) {
        Map<Long, BigDecimal> shares = split(amount, commitments(1, first, 2, second, 3, third));

        assertThat(shares).hasSize(3);
        assertThat(shares.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add))
                .isEqualByComparingTo(amount);
    }

    @Test
    void splitsOneMillionAcrossThreeEqualCommitments() {
        assertThat(split("1000000.00", commitments(1, "5000000.00", 2, "5000000.00", 3, "5000000.00")))
                .containsExactlyInAnyOrderEntriesOf(
                        commitments(1, "333333.34", 2, "333333.33", 3, "333333.33"));
    }

    private Map<Long, BigDecimal> split(String amount, Map<Long, BigDecimal> commitments) {
        return splitter.split(new BigDecimal(amount), commitments);
    }

    /** Builds an ordered map from alternating investor IDs and amounts. */
    private static Map<Long, BigDecimal> commitments(Object... idsAndAmounts) {
        Map<Long, BigDecimal> result = new LinkedHashMap<>();
        for (int i = 0; i < idsAndAmounts.length; i += 2) {
            result.put(((Integer) idsAndAmounts[i]).longValue(), new BigDecimal((String) idsAndAmounts[i + 1]));
        }
        return result;
    }
}
