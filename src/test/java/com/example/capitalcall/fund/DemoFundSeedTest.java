package com.example.capitalcall.fund;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.jdbc.core.JdbcTemplate;

@DataJpaTest
class DemoFundSeedTest {

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void seedsOnlyTheThreeDemoFunds() {
        assertThat(jdbc.queryForList("select id from fund order by id", Long.class)).containsExactly(1L, 10L, 20L);
    }

    @Test
    void seedsDemoFundIWithThreeEqualInvestors() {
        assertThat(jdbc.queryForList(
                "select commitment from investor where fund_id = 1 order by id", BigDecimal.class))
                .containsExactly(
                        new BigDecimal("5000000.00"),
                        new BigDecimal("5000000.00"),
                        new BigDecimal("5000000.00"));
    }

    @Test
    void seedsDemoFundIIWithThreeUnequalInvestors() {
        assertThat(jdbc.queryForObject("select name from fund where id = 10", String.class))
                .isEqualTo("Demo Fund II");
        assertThat(jdbc.query(
                "select id, name, commitment from investor where fund_id = 10 order by id",
                (row, i) -> tuple(row.getLong("id"), row.getString("name"), row.getBigDecimal("commitment"))))
                .containsExactly(
                        tuple(101L, "Investor D", new BigDecimal("10000000.00")),
                        tuple(102L, "Investor E", new BigDecimal("6000000.00")),
                        tuple(103L, "Investor F", new BigDecimal("4000000.00")));
    }

    @Test
    void seedsDemoFundIIIWithTwoEqualInvestors() {
        assertThat(jdbc.queryForList("select name from fund where id = 20", String.class))
                .containsExactly("Demo Fund III");
        assertThat(jdbc.query(
                "select id, name, commitment from investor where fund_id = 20 order by id",
                (row, i) -> tuple(row.getLong("id"), row.getString("name"), row.getBigDecimal("commitment"))))
                .containsExactly(
                        tuple(201L, "Investor G", new BigDecimal("2500000.00")),
                        tuple(202L, "Investor H", new BigDecimal("2500000.00")));
    }
}
