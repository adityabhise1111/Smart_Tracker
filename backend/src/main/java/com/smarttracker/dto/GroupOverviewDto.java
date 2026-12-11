package com.smarttracker.dto;

import com.smarttracker.model.Category;
import com.smarttracker.model.Expense;
import com.smarttracker.model.Group;
import com.smarttracker.model.Settlement;
import com.smarttracker.model.User;

import java.util.List;
import java.util.Map;

public record GroupOverviewDto(
        Group group,
        List<User> members,
        List<Expense> expenses,
        List<Settlement> settlements,
        Map<String, Long> netBalances,
        List<TransferViewDto> rawPairwiseDebts,
        List<TransferViewDto> simplifiedTransfers,
        int rawTransactionCount,
        int simplifiedTransactionCount,
        int transactionsSaved,
        long totalSpentCents,
        Map<Category, Long> categoryTotals,
        List<SpenderSummaryDto> topSpenders
) {
    public record TransferViewDto(
            String fromUserId,
            String fromUserName,
            String toUserId,
            String toUserName,
            long amountCents
    ) {
    }

    public record SpenderSummaryDto(
            String userId,
            String userName,
            long totalPaidCents
    ) {
    }
}
