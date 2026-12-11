package com.smarttracker.service;

import com.smarttracker.dto.CreateExpenseRequest;
import com.smarttracker.exception.ResourceNotFoundException;
import com.smarttracker.exception.ValidationException;
import com.smarttracker.model.Category;
import com.smarttracker.model.Expense;
import com.smarttracker.model.ExpenseSplit;
import com.smarttracker.model.Group;
import com.smarttracker.model.TrackerStore;
import com.smarttracker.repository.StorageRepository;
import com.smarttracker.strategy.SplitInput;
import com.smarttracker.strategy.SplitStrategy;
import com.smarttracker.strategy.SplitStrategyFactory;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Service
public class ExpenseService {

    private final StorageRepository storageRepository;
    private final SplitStrategyFactory splitStrategyFactory;

    public ExpenseService(StorageRepository storageRepository, SplitStrategyFactory splitStrategyFactory) {
        this.storageRepository = storageRepository;
        this.splitStrategyFactory = splitStrategyFactory;
    }

    public List<Expense> listExpenses(String groupId, Category category) {
        return storageRepository.read(store -> store.getExpenses().stream()
                .filter(e -> groupId == null || groupId.isBlank() || groupId.equals(e.getGroupId()))
                .filter(e -> category == null || category == e.getCategory())
                .sorted(Comparator.comparing(Expense::getExpenseDate).reversed()
                        .thenComparing(Expense::getCreatedAt).reversed())
                .toList());
    }

    public Expense createExpense(CreateExpenseRequest request) {
        return storageRepository.write(store -> createExpenseInStore(store, request));
    }

    public Expense createExpenseInStore(TrackerStore store, CreateExpenseRequest request) {
        Group group = GroupService.requireGroup(store, request.groupId());

        if (!store.getUsers().containsKey(request.paidByUserId())) {
            throw new ResourceNotFoundException("Payer user not found: " + request.paidByUserId());
        }
        if (!group.getMemberIds().contains(request.paidByUserId())) {
            throw new ValidationException("Payer must be a member of group " + group.getName());
        }

        List<SplitInput> splitInputs = request.splits().stream()
                .map(dto -> {
                    if (!store.getUsers().containsKey(dto.userId())) {
                        throw new ResourceNotFoundException("Participant user not found: " + dto.userId());
                    }
                    if (!group.getMemberIds().contains(dto.userId())) {
                        throw new ValidationException("Participant " + dto.userId() + " is not a member of group " + group.getName());
                    }
                    return new SplitInput(dto.userId(), dto.exactAmountCents(), dto.percentage());
                })
                .toList();

        SplitStrategy strategy = splitStrategyFactory.getStrategy(request.splitType());
        List<ExpenseSplit> calculatedSplits = strategy.calculateSplits(request.amountCents(), splitInputs);

        Expense expense = new Expense(
                "exp_" + UUID.randomUUID().toString().substring(0, 8),
                group.getId(),
                request.description().trim(),
                request.amountCents(),
                (request.currency() != null && !request.currency().isBlank()) ? request.currency().trim().toUpperCase() : "USD",
                request.category() != null ? request.category() : Category.OTHER,
                request.paidByUserId(),
                request.splitType(),
                calculatedSplits,
                request.expenseDate() != null ? request.expenseDate() : LocalDate.now(),
                Instant.now()
        );
        store.getExpenses().add(expense);
        return expense;
    }

    public void deleteExpense(String expenseId) {
        storageRepository.write(store -> {
            boolean removed = store.getExpenses().removeIf(e -> e.getId().equals(expenseId));
            if (!removed) {
                throw new ResourceNotFoundException("Expense not found: " + expenseId);
            }
            return null;
        });
    }
}
