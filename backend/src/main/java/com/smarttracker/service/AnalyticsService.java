package com.smarttracker.service;

import com.smarttracker.algorithm.BalanceNode;
import com.smarttracker.dto.DashboardSummaryDto;
import com.smarttracker.dto.GroupOverviewDto;
import com.smarttracker.model.Category;
import com.smarttracker.model.Expense;
import com.smarttracker.model.User;
import com.smarttracker.repository.StorageRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

@Service
public class AnalyticsService {

    private final StorageRepository storageRepository;

    public AnalyticsService(StorageRepository storageRepository) {
        this.storageRepository = storageRepository;
    }

    public DashboardSummaryDto getDashboardSummary() {
        return storageRepository.read(store -> {
            List<Expense> expenses = store.getExpenses();
            long totalVolume = expenses.stream().mapToLong(Expense::getAmountCents).sum();
            Map<Category, Long> categoryTotals = computeCategoryTotals(expenses);
            List<GroupOverviewDto.SpenderSummaryDto> topSpenders =
                    computeTopSpenders(expenses, store.getUsers());

            return new DashboardSummaryDto(
                    store.getUsers().size(),
                    store.getGroups().size(),
                    expenses.size(),
                    store.getSettlements().size(),
                    totalVolume,
                    categoryTotals,
                    topSpenders
            );
        });
    }

    public Map<Category, Long> computeCategoryTotals(List<Expense> expenses) {
        Map<Category, Long> totals = new EnumMap<>(Category.class);
        for (Expense expense : expenses) {
            Category cat = expense.getCategory() != null ? expense.getCategory() : Category.OTHER;
            totals.merge(cat, expense.getAmountCents(), Long::sum);
        }
        return totals;
    }

    public List<GroupOverviewDto.SpenderSummaryDto> computeTopSpenders(
            List<Expense> expenses,
            Map<String, User> usersById) {
        HashMap<String, Long> paidByUser = new HashMap<>();
        for (Expense expense : expenses) {
            paidByUser.merge(expense.getPaidByUserId(), expense.getAmountCents(), Long::sum);
        }

        PriorityQueue<BalanceNode> maxHeap = new PriorityQueue<>(
                Comparator.comparingLong(BalanceNode::amountCents).reversed()
                        .thenComparing(BalanceNode::userId)
        );
        for (Map.Entry<String, Long> entry : paidByUser.entrySet()) {
            maxHeap.offer(new BalanceNode(entry.getKey(), entry.getValue()));
        }

        List<GroupOverviewDto.SpenderSummaryDto> ranked = new ArrayList<>();
        while (!maxHeap.isEmpty()) {
            BalanceNode node = maxHeap.poll();
            User user = usersById.get(node.userId());
            String name = user != null ? user.getName() : node.userId();
            ranked.add(new GroupOverviewDto.SpenderSummaryDto(node.userId(), name, node.amountCents()));
        }
        return ranked;
    }
}
