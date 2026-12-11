package com.smarttracker.strategy;

import com.smarttracker.exception.ValidationException;
import com.smarttracker.model.ExpenseSplit;
import com.smarttracker.model.SplitType;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Component
public class ExactSplitStrategy implements SplitStrategy {

    @Override
    public SplitType getType() {
        return SplitType.EXACT;
    }

    @Override
    public List<ExpenseSplit> calculateSplits(long totalAmountCents, List<SplitInput> inputs) {
        if (totalAmountCents <= 0) {
            throw new ValidationException("Expense amount must be greater than zero.");
        }
        if (inputs == null || inputs.isEmpty()) {
            throw new ValidationException("At least one participant is required for an exact split.");
        }

        Set<String> seenUsers = new HashSet<>();
        long sumCents = 0L;
        List<ExpenseSplit> splits = new ArrayList<>(inputs.size());

        for (SplitInput input : inputs) {
            if (input.userId() == null || input.userId().isBlank()) {
                throw new ValidationException("Participant userId cannot be blank.");
            }
            if (!seenUsers.add(input.userId())) {
                throw new ValidationException("Duplicate participant in split: " + input.userId());
            }
            if (input.exactAmountCents() == null || input.exactAmountCents() < 0) {
                throw new ValidationException("Exact split amount must be >= 0 for user: " + input.userId());
            }
            long cents = input.exactAmountCents();
            sumCents += cents;
            BigDecimal pct = BigDecimal.valueOf(cents * 100.0)
                    .divide(BigDecimal.valueOf(totalAmountCents), 2, RoundingMode.HALF_UP);
            splits.add(new ExpenseSplit(input.userId(), cents, pct));
        }

        if (sumCents != totalAmountCents) {
            throw new ValidationException(
                    "Exact split amounts (" + sumCents + " cents) must sum to total expense (" + totalAmountCents + " cents).");
        }
        return splits;
    }
}
