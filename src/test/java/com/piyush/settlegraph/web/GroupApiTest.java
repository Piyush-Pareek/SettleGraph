package com.piyush.settlegraph.web;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** End-to-end flow through the REST API, backed by in-memory H2. */
@SpringBootTest
@AutoConfigureMockMvc
class GroupApiTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    ObjectMapper json;

    private JsonNode postJson(String url, String body, int expectedStatus) throws Exception {
        String res = mvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().is(expectedStatus))
                .andReturn().getResponse().getContentAsString();
        return json.readTree(res);
    }

    @Test
    void fullFlow_addExpensesCheckBalancesSettle() throws Exception {
        long g = postJson("/groups", "{\"name\":\"Room 204\"}", 201).get("id").asLong();
        long rahul = postJson("/groups/" + g + "/members", "{\"name\":\"Rahul\"}", 201).get("id").asLong();
        long amit = postJson("/groups/" + g + "/members", "{\"name\":\"Amit\"}", 201).get("id").asLong();
        long neha = postJson("/groups/" + g + "/members", "{\"name\":\"Neha\"}", 201).get("id").asLong();

        // Rahul paid 900 for dinner, split between all 3
        postJson("/groups/" + g + "/expenses",
                "{\"description\":\"Dinner\",\"amount\":900,\"paidBy\":" + rahul + "}", 201);
        // Amit paid 300 for cab, split between Amit and Neha
        postJson("/groups/" + g + "/expenses",
                "{\"description\":\"Cab\",\"amount\":300,\"paidBy\":" + amit
                        + ",\"splitBetween\":[" + amit + "," + neha + "]}", 201);

        // Rahul +600, Amit 300-300-150 = -150, Neha -300-150 = -450
        mvc.perform(get("/groups/" + g + "/balances"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Rahul"))
                .andExpect(jsonPath("$[0].net").value(600.00))
                .andExpect(jsonPath("$[1].net").value(-150.00))
                .andExpect(jsonPath("$[2].net").value(-450.00));

        JsonNode settled = postJson("/groups/" + g + "/settle", "", 200);
        org.junit.jupiter.api.Assertions.assertEquals(2, settled.get("paymentCount").asInt());
        // Biggest debtor (Neha, 450) pays the biggest creditor (Rahul) first
        org.junit.jupiter.api.Assertions.assertEquals("Neha", settled.get("payments").get(0).get("fromName").asText());

        // After settling everyone is at zero, and settling again does nothing
        mvc.perform(get("/groups/" + g + "/balances"))
                .andExpect(jsonPath("$[0].status").value("settled"))
                .andExpect(jsonPath("$[1].status").value("settled"))
                .andExpect(jsonPath("$[2].status").value("settled"));
        org.junit.jupiter.api.Assertions.assertEquals(0,
                postJson("/groups/" + g + "/settle", "", 200).get("paymentCount").asInt());
    }

    @Test
    void unevenSplitKeepsEveryPaisa() throws Exception {
        long g = postJson("/groups", "{\"name\":\"Trip\"}", 201).get("id").asLong();
        long a = postJson("/groups/" + g + "/members", "{\"name\":\"A\"}", 201).get("id").asLong();
        postJson("/groups/" + g + "/members", "{\"name\":\"B\"}", 201);
        postJson("/groups/" + g + "/members", "{\"name\":\"C\"}", 201);

        JsonNode exp = postJson("/groups/" + g + "/expenses",
                "{\"description\":\"Snacks\",\"amount\":100,\"paidBy\":" + a + "}", 201);
        // 100 / 3 = 33.34 + 33.33 + 33.33
        org.junit.jupiter.api.Assertions.assertEquals("33.34", exp.get("splits").get(0).get("share").decimalValue().toPlainString());
        org.junit.jupiter.api.Assertions.assertEquals("33.33", exp.get("splits").get(1).get("share").decimalValue().toPlainString());
    }

    @Test
    void exactSplitsMustAddUp() throws Exception {
        long g = postJson("/groups", "{\"name\":\"Exact\"}", 201).get("id").asLong();
        long a = postJson("/groups/" + g + "/members", "{\"name\":\"A\"}", 201).get("id").asLong();
        long b = postJson("/groups/" + g + "/members", "{\"name\":\"B\"}", 201).get("id").asLong();

        postJson("/groups/" + g + "/expenses",
                "{\"description\":\"Bill\",\"amount\":500,\"paidBy\":" + a
                        + ",\"exactSplits\":{\"" + a + "\":100,\"" + b + "\":300}}", 400);
        postJson("/groups/" + g + "/expenses",
                "{\"description\":\"Bill\",\"amount\":500,\"paidBy\":" + a
                        + ",\"exactSplits\":{\"" + a + "\":100,\"" + b + "\":400}}", 201);
    }

    @Test
    void listsGroupsWithMembers() throws Exception {
        long g = postJson("/groups", "{\"name\":\"Listed\"}", 201).get("id").asLong();
        postJson("/groups/" + g + "/members", "{\"name\":\"Riya\"}", 201);

        JsonNode all = json.readTree(mvc.perform(get("/groups")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString());
        JsonNode listed = null;
        for (JsonNode node : all) {
            if (node.get("id").asLong() == g) listed = node;
        }
        org.junit.jupiter.api.Assertions.assertNotNull(listed);
        org.junit.jupiter.api.Assertions.assertEquals("Riya", listed.get("members").get(0).get("name").asText());
    }

    @Test
    void metaReportsDemoModeOff() throws Exception {
        mvc.perform(get("/meta")).andExpect(status().isOk()).andExpect(jsonPath("$.demo").value(false));
    }

    @Test
    void servesTheWebPage() throws Exception {
        mvc.perform(get("/index.html"))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content()
                        .string(org.hamcrest.Matchers.containsString("SettleGraph")));
    }

    @Test
    void validationAndNotFoundErrors() throws Exception {
        postJson("/groups", "{\"name\":\"\"}", 400);
        mvc.perform(get("/groups/999999/balances")).andExpect(status().isNotFound());

        long g = postJson("/groups", "{\"name\":\"Errors\"}", 201).get("id").asLong();
        long a = postJson("/groups/" + g + "/members", "{\"name\":\"A\"}", 201).get("id").asLong();
        postJson("/groups/" + g + "/members", "{\"name\":\"a\"}", 400);   // duplicate name
        postJson("/groups/" + g + "/expenses",
                "{\"description\":\"X\",\"amount\":-5,\"paidBy\":" + a + "}", 400); // negative amount
        postJson("/groups/" + g + "/expenses",
                "{\"description\":\"X\",\"amount\":10.555,\"paidBy\":" + a + "}", 400); // 3 decimals
        postJson("/groups/" + g + "/expenses",
                "{\"description\":\"X\",\"amount\":10,\"paidBy\":424242}", 400); // payer not in group
    }
}
