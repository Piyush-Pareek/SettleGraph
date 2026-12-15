package com.piyush.settlegraph.web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Boots the app exactly like the live demo: "demo" profile with seeded sample data. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("demo")
class DemoModeTest {

    @Autowired
    MockMvc mvc;

    @Test
    void demoStartsWithSampleTrip() throws Exception {
        mvc.perform(get("/meta")).andExpect(jsonPath("$.demo").value(true));
        mvc.perform(get("/groups"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Goa trip"))
                .andExpect(jsonPath("$[0].members.length()").value(4));
        // Rahul paid for most things: he should get back 3500
        mvc.perform(get("/groups/1/balances"))
                .andExpect(jsonPath("$[0].name").value("Rahul"))
                .andExpect(jsonPath("$[0].net").value(3500.00));
        // 3 debtors, 1 creditor -> 3 payments
        mvc.perform(get("/groups/1/settle/preview")).andExpect(jsonPath("$.paymentCount").value(3));
    }
}
