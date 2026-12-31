package com.example.capitalcall.call;

import static org.hamcrest.Matchers.comparesEqualTo;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.ResultMatcher;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
class CapitalCallApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbc;

    /** Keeps the fixed due date below in the future, whenever the tests run. */
    @TestConfiguration
    static class FixedClock {

        @Bean
        @Primary
        Clock fixedClock() {
            return Clock.fixed(Instant.parse("2027-01-01T12:00:00Z"), ZoneOffset.UTC);
        }
    }

    @Test
    void createsACallAndReturnsEachShare() throws Exception {
        expectTheMillionDollarCall(createCall(1).andExpect(status().isCreated()));
    }

    @Test
    @Transactional
    void splitsByTheCommitmentsOfTheFund() throws Exception {
        jdbc.update("insert into fund (id, name) values (2, 'Unequal Fund')");
        jdbc.update("""
                insert into investor (id, fund_id, name, commitment) values
                    (21, 2, 'Small', 1000000.00),
                    (22, 2, 'Large', 3000000.00)
                """);

        createCall(2)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.shares", hasSize(2)))
                .andExpect(jsonPath("$.shares[0].investorId").value(21))
                .andExpect(money("$.shares[0].amount", "250000.00"))
                .andExpect(jsonPath("$.shares[1].investorId").value(22))
                .andExpect(money("$.shares[1].amount", "750000.00"));
    }

    @Test
    void returnsTheSavedCall() throws Exception {
        String created = createCall(1)
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Number id = JsonPath.read(created, "$.id");

        expectTheMillionDollarCall(mockMvc.perform(get("/capital-calls/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id)));
    }

    @Test
    void creatingACallForAnUnknownFundIsNotFound() throws Exception {
        createCall(999)
                .andExpect(status().isNotFound())
                .andExpect(status().reason("Fund 999 not found"));
    }

    @Test
    void gettingAnUnknownCallIsNotFound() throws Exception {
        mockMvc.perform(get("/capital-calls/999"))
                .andExpect(status().isNotFound())
                .andExpect(status().reason("Capital call 999 not found"));
    }

    @Test
    @Transactional
    void rejectsACallThatPushesTheTotalAboveTheCommitments() throws Exception {
        jdbc.update("insert into fund (id, name) values (3, 'Small Fund'), (4, 'Other Fund')");
        jdbc.update("""
                insert into investor (id, fund_id, name, commitment) values
                    (31, 3, 'First', 500000.00),
                    (32, 3, 'Second', 1500000.00),
                    (41, 4, 'Other', 1000000.00)
                """);
        createCall(4).andExpect(status().isCreated());

        createCall(3).andExpect(status().isCreated());
        createCall(3).andExpect(status().isCreated());
        createCall(3, "0.01")
                .andExpect(status().isUnprocessableContent())
                .andExpect(status().reason("Total calls would exceed the fund's commitments of 2000000.00"));
    }

    private ResultActions createCall(long fundId) throws Exception {
        return createCall(fundId, "1000000.00");
    }

    private ResultActions createCall(long fundId, String amount) throws Exception {
        return mockMvc.perform(post("/funds/{fundId}/capital-calls", fundId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"amount": %s, "dueDate": "2027-01-31"}
                        """.formatted(amount)));
    }

    private void expectTheMillionDollarCall(ResultActions result) throws Exception {
        result.andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.fundId").value(1))
                .andExpect(money("$.amount", "1000000.00"))
                .andExpect(jsonPath("$.dueDate").value("2027-01-31"))
                .andExpect(jsonPath("$.shares", hasSize(3)))
                .andExpect(jsonPath("$.shares[0].investorId").value(1))
                .andExpect(jsonPath("$.shares[0].investorName").isNotEmpty())
                .andExpect(money("$.shares[0].amount", "333333.34"))
                .andExpect(jsonPath("$.shares[1].investorId").value(2))
                .andExpect(money("$.shares[1].amount", "333333.33"))
                .andExpect(jsonPath("$.shares[2].investorId").value(3))
                .andExpect(money("$.shares[2].amount", "333333.33"));
    }

    private ResultMatcher money(String path, String expected) {
        return jsonPath(path).value(comparesEqualTo(new BigDecimal(expected)), BigDecimal.class);
    }
}
