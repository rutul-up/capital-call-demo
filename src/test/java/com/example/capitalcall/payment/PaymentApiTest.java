package com.example.capitalcall.payment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.hamcrest.Matchers.comparesEqualTo;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.math.BigDecimal;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.ResultMatcher;
import org.springframework.transaction.support.TransactionTemplate;

/** Each test pays against its own $1,000.00 call, split 333.34, 333.33 and 333.33. */
@SpringBootTest
@AutoConfigureMockMvc
class PaymentApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PaymentService payments;

    @Autowired
    private TransactionTemplate transaction;

    private Number callId;

    @BeforeEach
    void createCall() throws Exception {
        String created = mockMvc.perform(post("/funds/1/capital-calls")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"amount": 1000.00, "dueDate": "2099-01-31"}
                                """))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        callId = JsonPath.read(created, "$.id");
    }

    @Test
    void recordsAPayment() throws Exception {
        pay(1, "100.00", "WIRE-1")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.capitalCallId").value(callId))
                .andExpect(jsonPath("$.investorId").value(1))
                .andExpect(money("$.amount", "100.00"))
                .andExpect(jsonPath("$.reference").value("WIRE-1"));

        outstanding().andExpect(money("$.totals.paid", "100.00"));
    }

    @Test
    void showsOutstandingAfterPartialPayments() throws Exception {
        pay(1, "100.00", "WIRE-1").andExpect(status().isCreated());
        pay(1, "50.50", "WIRE-2").andExpect(status().isCreated());
        pay(2, "333.33", "WIRE-3").andExpect(status().isCreated());

        outstanding()
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.capitalCallId").value(callId))
                .andExpect(jsonPath("$.investors", hasSize(3)))
                .andExpect(jsonPath("$.investors[0].investorId").value(1))
                .andExpect(jsonPath("$.investors[0].investorName").value("Investor A"))
                .andExpect(money("$.investors[0].called", "333.34"))
                .andExpect(money("$.investors[0].paid", "150.50"))
                .andExpect(money("$.investors[0].outstanding", "182.84"))
                .andExpect(jsonPath("$.investors[1].investorId").value(2))
                .andExpect(money("$.investors[1].outstanding", "0.00"))
                .andExpect(jsonPath("$.investors[2].investorId").value(3))
                .andExpect(money("$.investors[2].paid", "0.00"))
                .andExpect(money("$.investors[2].outstanding", "333.33"))
                .andExpect(money("$.totals.called", "1000.00"))
                .andExpect(money("$.totals.paid", "483.83"))
                .andExpect(money("$.totals.outstanding", "516.17"));
    }

    @Test
    void overpaymentReturns422AndSavesNothing() throws Exception {
        pay(1, "333.35", "WIRE-1").andExpect(status().is(422));

        outstanding().andExpect(money("$.totals.paid", "0.00"));
    }

    @Test
    void sameReferenceTwiceIsRecordedOnce() throws Exception {
        String first = pay(1, "100.00", "WIRE-1")
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Number paymentId = JsonPath.read(first, "$.id");

        pay(1, "100.00", "WIRE-1")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(paymentId));

        outstanding().andExpect(money("$.totals.paid", "100.00"));
    }

    @Test
    void simultaneousPaymentsCannotOverpayAShare() throws Exception {
        ExecutorService otherRequest = Executors.newSingleThreadExecutor();
        try {
            Future<Integer> second = transaction.execute(status -> {
                payments.record(callId.longValue(), new PaymentRequest(1L, new BigDecimal("333.34"), "WIRE-1"));
                Future<Integer> request = otherRequest.submit(
                        () -> pay(1, "333.34", "WIRE-2").andReturn().getResponse().getStatus());
                // The first payment is not committed yet, so the second must wait for it.
                assertThatExceptionOfType(TimeoutException.class)
                        .isThrownBy(() -> request.get(300, TimeUnit.MILLISECONDS));
                return request;
            });

            assertThat(second.get(5, TimeUnit.SECONDS)).isEqualTo(422);
        } finally {
            otherRequest.shutdownNow();
        }
        outstanding().andExpect(money("$.totals.paid", "333.34"));
    }

    @Test
    void outstandingForAnUnknownCallIsNotFound() throws Exception {
        mockMvc.perform(get("/capital-calls/999999/outstanding"))
                .andExpect(status().isNotFound())
                .andExpect(status().reason("Capital call 999999 not found"));
    }

    private ResultActions pay(long investorId, String amount, String reference) throws Exception {
        return mockMvc.perform(post("/capital-calls/{id}/payments", callId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"investorId": %d, "amount": %s, "reference": "%s"}
                        """.formatted(investorId, amount, reference)));
    }

    private ResultActions outstanding() throws Exception {
        return mockMvc.perform(get("/capital-calls/{id}/outstanding", callId));
    }

    private ResultMatcher money(String path, String expected) {
        return jsonPath(path).value(comparesEqualTo(new BigDecimal(expected)), BigDecimal.class);
    }
}
