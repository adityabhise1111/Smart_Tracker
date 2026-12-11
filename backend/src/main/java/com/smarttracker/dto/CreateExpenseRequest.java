package com.smarttracker.dto;

import com.smarttracker.model.Category;
import com.smarttracker.model.SplitType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.time.LocalDate;
import java.util.List;

public record CreateExpenseRequest(
        @NotBlank(message = "groupId is required") String groupId,
        @NotBlank(message = "Description is required") String description,
        @Positive(message = "amountCents must be positive") long amountCents,
        String currency,
        Category category,
        @NotBlank(message = "paidByUserId is required") String paidByUserId,
        @NotNull(message = "splitType is required") SplitType splitType,
        @NotEmpty(message = "At least one split participant is required") @Valid List<SplitInputDto> splits,
        LocalDate expenseDate
) {
}
