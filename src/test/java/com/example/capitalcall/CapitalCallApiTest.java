package com.example.capitalcall;

import static org.hamcrest.Matchers.comparesEqualTo;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.ResultMatcher;

@SpringBootTest
@AutoConfigureMockMvc
class CapitalCallApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void createsACallAndReturnsEachShare() throws Exception {
        expectTheMillionDollarCall(createCall(1).andExpect(status().isCreated()));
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

    private ResultActions createCall(long fundId) throws Exception {
        return mockMvc.perform(post("/funds/{fundId}/capital-calls", fundId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"amount": 1000000.00, "dueDate": "2027-01-31"}
                        """));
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
