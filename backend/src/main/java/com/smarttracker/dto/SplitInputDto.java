package com.smarttracker.dto;

import jakarta.validation.constraints.NotBlank;
import java.math.BigDecimal;

public record SplitInputDto(
        @NotBlank(message = "Participant userId is required") String userId,
        Long exactAmountCents,
        BigDecimal percentage
) {
}
