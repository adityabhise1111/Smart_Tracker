package com.smarttracker.service;

import com.smarttracker.algorithm.GreedyDebtSimplifier;
import com.smarttracker.dto.ImportReportDto;
import com.smarttracker.model.Group;
import com.smarttracker.model.User;
import com.smarttracker.repository.JsonFileStorageRepository;
import com.smarttracker.strategy.EqualSplitStrategy;
import com.smarttracker.strategy.ExactSplitStrategy;
import com.smarttracker.strategy.PercentageSplitStrategy;
import com.smarttracker.strategy.SplitStrategyFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class FileIOServiceTest {

    @TempDir
    Path tempDir;

    private JsonFileStorageRepository repo;
    private FileIOService fileIOService;

    @BeforeEach
    void setUp() {
        repo = new JsonFileStorageRepository(tempDir.resolve("io-store.json").toString());
        repo.init();
        SplitStrategyFactory factory = new SplitStrategyFactory(List.of(
                new EqualSplitStrategy(),
                new ExactSplitStrategy(),
                new PercentageSplitStrategy()
        ));
        ExpenseService expenseService = new ExpenseService(repo, factory);
        AnalyticsService analyticsService = new AnalyticsService(repo);
        GroupService groupService = new GroupService(repo, new GreedyDebtSimplifier(), analyticsService);
        fileIOService = new FileIOService(repo, groupService, expenseService);

        repo.write(store -> {
            store.getUsers().put("u1", new User("u1", "Alice", "alice@test.com", "#10b981", Instant.now()));
            store.getUsers().put("u2", new User("u2", "Bob", "bob@test.com", "#3b82f6", Instant.now()));
            store.getGroups().put("g1", new Group("g1", "Roommates", "Apt", List.of("u1", "u2"), Instant.now()));
            return null;
        });
    }

    @Test
    void importsAndExportsCsvRoundTrip() {
        String csv = """
                description,amount,currency,category,paidByEmail,date,splitType,splits
                Groceries,50.00,USD,FOOD,alice@test.com,2026-12-10,EQUAL,ALL
                Internet,30.00,USD,UTILITIES,bob@test.com,2026-12-11,EXACT,alice@test.com=15.00;bob@test.com=15.00
                """;

        ImportReportDto report = fileIOService.importExpensesCsv(
                "g1",
                new ByteArrayInputStream(csv.getBytes(StandardCharsets.UTF_8))
        );

        assertThat(report.importedCount()).isEqualTo(2);
        assertThat(report.skippedCount()).isZero();

        String exportedExpenses = new String(fileIOService.exportGroupExpensesCsv("g1"), StandardCharsets.UTF_8);
        assertThat(exportedExpenses).contains("Groceries", "50.00", "Internet", "30.00");

        String exportedDebts = new String(fileIOService.exportSimplifiedDebtsCsv("g1"), StandardCharsets.UTF_8);
        assertThat(exportedDebts).contains("Bob", "Alice", "10.00");
    }

    @Test
    void importsJsonArrayAndExportsGroupReportJson() {
        String json = """
                [
                  {
                    "description": "Cab Ride",
                    "amount": "24.00",
                    "category": "TRAVEL",
                    "paidByEmail": "alice@test.com",
                    "splitType": "PERCENTAGE",
                    "splits": [
                      {"email": "alice@test.com", "percentage": 50},
                      {"email": "bob@test.com", "percentage": 50}
                    ]
                  }
                ]
                """;

        ImportReportDto report = fileIOService.importExpensesJson(
                "g1",
                new ByteArrayInputStream(json.getBytes(StandardCharsets.UTF_8))
        );

        assertThat(report.importedCount()).isEqualTo(1);
        assertThat(report.skippedCount()).isZero();

        String exportedJson = new String(fileIOService.exportGroupJson("g1"), StandardCharsets.UTF_8);
        assertThat(exportedJson).contains("Cab Ride", "simplifiedTransfers", "netBalances");
    }
}
