package com.example.capitalcall.call;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.client.RestTestClient;
import org.springframework.transaction.support.TransactionTemplate;

/** Runs on a real port because MockMvc does not render the error body. */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
class CapitalCallErrorTest {

    @LocalServerPort
    private int port;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private TransactionTemplate transaction;

    @ParameterizedTest
    @CsvSource({
        "1, 0, 400, Bad Request, Amount must be greater than zero",
        "999, 100.00, 404, Not Found, Fund 999 not found",
        "1, 15000000.01, 422, Unprocessable Content, Total calls would exceed the fund's commitments of 15000000.00"
    })
    void rejectsWithOneErrorFormatAndSavesNothing(
            long fundId, String amount, int status, String error, String message) {
        expectErrorAndNothingSaved(fundId, callOf(amount), status, error, message);
    }

    @Test
    void rejectsACallWhileAnotherIsBeingCreatedForTheSameFund() {
        transaction.executeWithoutResult(tx -> {
            jdbc.queryForList("select id from fund where id = 1 for update");

            expectErrorAndNothingSaved(1, callOf("100.00"), 409, "Conflict",
                    "Another capital call is being created for fund 1, try again");
        });
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "{\"amount\": \"abc\"}", "{\"amount\": 100.00, \"dueDate\": \"2027-02-30\"}"})
    void rejectsAnUnreadableBodyWithAClearMessage(String requestBody) {
        expectErrorAndNothingSaved(1, requestBody, 400, "Bad Request", "Request body is missing or has an invalid value");
    }

    private static String callOf(String amount) {
        return "{\"amount\": %s, \"dueDate\": \"%s\"}".formatted(amount, LocalDate.now().plusYears(1));
    }

    private void expectErrorAndNothingSaved(
            long fundId, String requestBody, int status, String error, String message) {
        int callsBefore = count("capital_call");
        int sharesBefore = count("capital_call_share");

        Map<String, Object> body = RestTestClient.bindToServer().baseUrl("http://localhost:" + port).build()
                .post().uri("/funds/{fundId}/capital-calls", fundId)
                .contentType(MediaType.APPLICATION_JSON)
                .body(requestBody)
                .exchange()
                .expectStatus().isEqualTo(status)
                .expectBody(new ParameterizedTypeReference<Map<String, Object>>() { })
                .returnResult().getResponseBody();

        assertThat(body).containsOnlyKeys("timestamp", "status", "error", "message", "path")
                .containsEntry("status", status)
                .containsEntry("error", error)
                .containsEntry("message", message)
                .containsEntry("path", "/funds/" + fundId + "/capital-calls");
        assertThat(count("capital_call")).isEqualTo(callsBefore);
        assertThat(count("capital_call_share")).isEqualTo(sharesBefore);
    }

    private int count(String table) {
        return jdbc.queryForObject("select count(*) from " + table, Integer.class);
    }
}
