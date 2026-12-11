package com.smarttracker;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class SmartTrackerApiIntegrationTest {

    @TempDir
    static Path tempDir;

    @DynamicPropertySource
    static void registerStoragePath(DynamicPropertyRegistry registry) {
        registry.add("smarttracker.storage.file", () -> tempDir.resolve("api-test-store.json").toString());
    }

    @Autowired
    private MockMvc mockMvc;

    @Test
    void seedsDemoDataAndComputesSimplifiedTransfersAndExports() throws Exception {
        mockMvc.perform(post("/api/demo/seed"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("grp_goa_trip"));

        mockMvc.perform(get("/api/groups/grp_goa_trip/overview"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalSpentCents").value(54000))
                .andExpect(jsonPath("$.simplifiedTransfers").isArray())
                .andExpect(jsonPath("$.rawTransactionCount").isNumber())
                .andExpect(jsonPath("$.simplifiedTransactionCount").isNumber());

        mockMvc.perform(get("/api/analytics/summary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userCount").value(4))
                .andExpect(jsonPath("$.groupCount").value(1))
                .andExpect(jsonPath("$.expenseCount").value(4));

        mockMvc.perform(get("/api/io/groups/grp_goa_trip/expenses.csv"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/csv"));

        mockMvc.perform(get("/api/io/groups/grp_goa_trip/debts.csv"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/csv"));

        mockMvc.perform(get("/api/io/groups/grp_goa_trip/report.json"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON));
    }

    @Test
    void createsExpenseRecordsSettlementAndImportsCsvViaRest() throws Exception {
        mockMvc.perform(post("/api/demo/seed")).andExpect(status().isOk());

        String expensePayload = """
                {
                  "groupId": "grp_goa_trip",
                  "description": "Airport Taxi",
                  "amountCents": 4000,
                  "currency": "USD",
                  "category": "TRAVEL",
                  "paidByUserId": "usr_aarav",
                  "splitType": "EQUAL",
                  "splits": [
                    {"userId": "usr_aarav"},
                    {"userId": "usr_maya"}
                  ]
                }
                """;

        mockMvc.perform(post("/api/expenses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(expensePayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.description").value("Airport Taxi"))
                .andExpect(jsonPath("$.splits.length()").value(2));

        String settlementPayload = """
                {
                  "groupId": "grp_goa_trip",
                  "fromUserId": "usr_maya",
                  "toUserId": "usr_aarav",
                  "amountCents": 2000,
                  "note": "UPI transfer"
                }
                """;

        mockMvc.perform(post("/api/settlements")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(settlementPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.amountCents").value(2000));

        String csvContent = """
                description,amount,currency,category,paidByEmail,date,splitType,splits
                Coffee Break,16.00,USD,FOOD,maya@smarttracker.dev,2026-12-11,EQUAL,ALL
                """;
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "expenses.csv",
                "text/csv",
                csvContent.getBytes(StandardCharsets.UTF_8)
        );

        mockMvc.perform(multipart("/api/io/groups/grp_goa_trip/import/csv").file(file))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.importedCount").value(1))
                .andExpect(jsonPath("$.skippedCount").value(0));
    }
}
