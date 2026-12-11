package com.smarttracker.service;

import com.smarttracker.dto.CreateExpenseRequest;
import com.smarttracker.dto.SplitInputDto;
import com.smarttracker.model.Category;
import com.smarttracker.model.Group;
import com.smarttracker.model.SplitType;
import com.smarttracker.model.User;
import com.smarttracker.repository.StorageRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

@Service
public class DemoDataService {

    private final StorageRepository storageRepository;
    private final ExpenseService expenseService;

    public DemoDataService(StorageRepository storageRepository, ExpenseService expenseService) {
        this.storageRepository = storageRepository;
        this.expenseService = expenseService;
    }

    public Group seedDemoData() {
        return storageRepository.write(store -> {
            store.getUsers().clear();
            store.getGroups().clear();
            store.getExpenses().clear();
            store.getSettlements().clear();

            Instant now = Instant.now();
            User aarav = new User("usr_aarav", "Aarav", "aarav@smarttracker.dev", "#10b981", now);
            User maya = new User("usr_maya", "Maya", "maya@smarttracker.dev", "#3b82f6", now);
            User rohan = new User("usr_rohan", "Rohan", "rohan@smarttracker.dev", "#8b5cf6", now);
            User zara = new User("usr_zara", "Zara", "zara@smarttracker.dev", "#f59e0b", now);

            store.getUsers().put(aarav.getId(), aarav);
            store.getUsers().put(maya.getId(), maya);
            store.getUsers().put(rohan.getId(), rohan);
            store.getUsers().put(zara.getId(), zara);

            Group goa = new Group(
                    "grp_goa_trip",
                    "Goa Weekend Trip",
                    "4-friend beach getaway showing greedy debt simplification",
                    List.of(aarav.getId(), maya.getId(), rohan.getId(), zara.getId()),
                    now
            );
            store.getGroups().put(goa.getId(), goa);

            List<SplitInputDto> allEqual = List.of(
                    new SplitInputDto(aarav.getId(), null, null),
                    new SplitInputDto(maya.getId(), null, null),
                    new SplitInputDto(rohan.getId(), null, null),
                    new SplitInputDto(zara.getId(), null, null)
            );

            // Aarav pays Villa Stay $240.00 split equally ($60 each)
            expenseService.createExpenseInStore(store, new CreateExpenseRequest(
                    goa.getId(), "Beachfront Villa Stay", 24000L, "USD",
                    Category.STAY, aarav.getId(), SplitType.EQUAL, allEqual, LocalDate.now().minusDays(2)
            ));

            // Maya pays Seafood Dinner $100.00 split by percentage (40%, 30%, 20%, 10%)
            expenseService.createExpenseInStore(store, new CreateExpenseRequest(
                    goa.getId(), "Shack Seafood Dinner", 10000L, "USD",
                    Category.FOOD, maya.getId(), SplitType.PERCENTAGE,
                    List.of(
                            new SplitInputDto(aarav.getId(), null, new BigDecimal("40")),
                            new SplitInputDto(maya.getId(), null, new BigDecimal("30")),
                            new SplitInputDto(rohan.getId(), null, new BigDecimal("20")),
                            new SplitInputDto(zara.getId(), null, new BigDecimal("10"))
                    ),
                    LocalDate.now().minusDays(1)
            ));

            // Rohan pays Scooter Rentals $80.00 split equally ($20 each)
            expenseService.createExpenseInStore(store, new CreateExpenseRequest(
                    goa.getId(), "Scooter & Fuel Rentals", 8000L, "USD",
                    Category.TRAVEL, rohan.getId(), SplitType.EQUAL, allEqual, LocalDate.now().minusDays(1)
            ));

            // Zara pays Water Sports $120.00 exact split
            expenseService.createExpenseInStore(store, new CreateExpenseRequest(
                    goa.getId(), "Parasailing & Jet Ski", 12000L, "USD",
                    Category.ENTERTAINMENT, zara.getId(), SplitType.EXACT,
                    List.of(
                            new SplitInputDto(aarav.getId(), 3000L, null),
                            new SplitInputDto(maya.getId(), 3000L, null),
                            new SplitInputDto(rohan.getId(), 3000L, null),
                            new SplitInputDto(zara.getId(), 3000L, null)
                    ),
                    LocalDate.now()
            ));

            return goa;
        });
    }

    public void resetAllData() {
        storageRepository.write(store -> {
            store.getUsers().clear();
            store.getGroups().clear();
            store.getExpenses().clear();
            store.getSettlements().clear();
            return null;
        });
    }
}
