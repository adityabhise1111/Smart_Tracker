package com.smarttracker.dto;

import com.smarttracker.model.Category;

import java.util.List;
import java.util.Map;

public record DashboardSummaryDto(
        int userCount,
        int groupCount,
        int expenseCount,
        int settlementCount,
        long totalVolumeCents,
        Map<Category, Long> categoryTotals,
        List<GroupOverviewDto.SpenderSummaryDto> topSpenders
) {
}
