package com.example.capitalcall.fund;

import static org.assertj.core.api.Assertions.assertThat;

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
    void seedsOneFundWithThreeInvestors() {
        assertThat(jdbc.queryForList("select id from fund", Long.class)).containsExactly(1L);
        assertThat(jdbc.queryForList(
                "select commitment from investor where fund_id = 1 order by id", BigDecimal.class))
                .containsExactly(
                        new BigDecimal("5000000.00"),
                        new BigDecimal("5000000.00"),
                        new BigDecimal("5000000.00"));
    }
}
