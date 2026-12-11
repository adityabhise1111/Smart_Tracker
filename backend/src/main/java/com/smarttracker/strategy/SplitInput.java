package com.smarttracker.strategy;

import java.math.BigDecimal;

public record SplitInput(String userId, Long exactAmountCents, BigDecimal percentage) {
}
