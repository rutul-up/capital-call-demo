package com.example.capitalcall.payment;

import static org.hamcrest.Matchers.comparesEqualTo;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.ApplicationContext;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.ResultMatcher;
import org.springframework.transaction.annotation.Transactional;

/** Checks the demo data the README describes. Tests that save roll back, so the data stays as seeded. */
@SpringBootTest
@AutoConfigureMockMvc
class DemoFundApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ApplicationContext context;

    @Test
    void call1IsFullyPaid() throws Exception {
        expectCall(1, "2000000.00", startupDate().minusDays(60), "1000000.00", "600000.00", "400000.00");

        outstanding(1)
                .andExpect(balance(0, 101, "1000000.00", "0.00"))
                .andExpect(balance(1, 102, "600000.00", "0.00"))
                .andExpect(balance(2, 103, "400000.00", "0.00"))
                .andExpect(money("$.totals.outstanding", "0.00"));
    }

    /** Shares round down to the cent, and the leftover cent goes to Investor D, the largest commitment. */
    @Test
    void call2IsPartlyPaid() throws Exception {
        expectCall(2, "1000000.01", startupDate().plusDays(30), "500000.01", "300000.00", "200000.00");

        outstanding(2)
                .andExpect(balance(0, 101, "500000.01", "0.00"))
                .andExpect(balance(1, 102, "100000.00", "200000.00"))
                .andExpect(balance(2, 103, "0.00", "200000.00"))
                .andExpect(money("$.totals.outstanding", "400000.00"));
    }

    @Test
    void call3IsPastDueWithNothingPaid() throws Exception {
        mockMvc.perform(get("/capital-calls/3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fundId").value(20))
                .andExpect(money("$.amount", "5000000.00"))
                .andExpect(jsonPath("$.dueDate").value(startupDate().minusDays(30).toString()))
                .andExpect(jsonPath("$.shares", hasSize(2)))
                .andExpect(jsonPath("$.shares[0].investorId").value(201))
                .andExpect(money("$.shares[0].amount", "2500000.00"))
                .andExpect(jsonPath("$.shares[1].investorId").value(202))
                .andExpect(money("$.shares[1].amount", "2500000.00"));

        mockMvc.perform(get("/capital-calls/3/outstanding"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.investors", hasSize(2)))
                .andExpect(balance(0, 201, "0.00", "2500000.00"))
                .andExpect(balance(1, 202, "0.00", "2500000.00"))
                .andExpect(money("$.totals.outstanding", "5000000.00"));
    }

    @Test
    @Transactional
    void anyNewCallOnDemoFundIIIIsRejected() throws Exception {
        postJson("/funds/20/capital-calls", """
                {"amount": 0.01, "dueDate": "2099-01-31"}
                """)
                .andExpect(status().isUnprocessableContent());
    }

    @Test
    @Transactional
    void aNewCallOnDemoFundIIStillSaves() throws Exception {
        postJson("/funds/10/capital-calls", """
                {"amount": 1000000.00, "dueDate": "2099-01-31"}
                """)
                .andExpect(status().isCreated())
                .andExpect(money("$.shares[0].amount", "500000.00"))
                .andExpect(money("$.shares[1].amount", "300000.00"))
                .andExpect(money("$.shares[2].amount", "200000.00"));
    }

    @Test
    @Transactional
    void aNewPaymentOnCall2StillSaves() throws Exception {
        postJson("/capital-calls/2/payments", """
                {"investorId": 102, "amount": 50000.00, "reference": "NEW-WIRE"}
                """)
                .andExpect(status().isCreated());

        outstanding(2).andExpect(balance(1, 102, "150000.00", "150000.00"));
    }

    private void expectCall(long id, String amount, LocalDate dueDate, String shareD, String shareE, String shareF)
            throws Exception {
        mockMvc.perform(get("/capital-calls/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fundId").value(10))
                .andExpect(money("$.amount", amount))
                .andExpect(jsonPath("$.dueDate").value(dueDate.toString()))
                .andExpect(jsonPath("$.shares", hasSize(3)))
                .andExpect(jsonPath("$.shares[0].investorId").value(101))
                .andExpect(money("$.shares[0].amount", shareD))
                .andExpect(jsonPath("$.shares[1].investorId").value(102))
                .andExpect(money("$.shares[1].amount", shareE))
                .andExpect(jsonPath("$.shares[2].investorId").value(103))
                .andExpect(money("$.shares[2].amount", shareF));
    }

    private ResultActions outstanding(long callId) throws Exception {
        return mockMvc.perform(get("/capital-calls/{id}/outstanding", callId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.investors", hasSize(3)));
    }

    private ResultActions postJson(String path, String body) throws Exception {
        return mockMvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    /** Due dates follow the New York business day, as they do for calls made through the API. */
    private LocalDate startupDate() {
        return LocalDate.ofInstant(Instant.ofEpochMilli(context.getStartupDate()), ZoneId.of("America/New_York"));
    }

    private ResultMatcher balance(int index, long investorId, String paid, String outstanding) {
        String investor = "$.investors[" + index + "]";
        return result -> {
            jsonPath(investor + ".investorId").value(investorId).match(result);
            money(investor + ".paid", paid).match(result);
            money(investor + ".outstanding", outstanding).match(result);
        };
    }

    private ResultMatcher money(String path, String expected) {
        return jsonPath(path).value(comparesEqualTo(new BigDecimal(expected)), BigDecimal.class);
    }
}
