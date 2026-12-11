package com.smarttracker.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

public record CreateSettlementRequest(
        @NotBlank(message = "groupId is required") String groupId,
        @NotBlank(message = "fromUserId is required") String fromUserId,
        @NotBlank(message = "toUserId is required") String toUserId,
        @Positive(message = "amountCents must be positive") long amountCents,
        String note
) {
}
