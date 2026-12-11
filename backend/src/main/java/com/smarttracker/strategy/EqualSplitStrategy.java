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
public class EqualSplitStrategy implements SplitStrategy {

    @Override
    public SplitType getType() {
        return SplitType.EQUAL;
    }

    @Override
    public List<ExpenseSplit> calculateSplits(long totalAmountCents, List<SplitInput> inputs) {
        if (totalAmountCents <= 0) {
            throw new ValidationException("Expense amount must be greater than zero.");
        }
        if (inputs == null || inputs.isEmpty()) {
            throw new ValidationException("At least one participant is required for an equal split.");
        }

        Set<String> seenUsers = new HashSet<>();
        for (SplitInput input : inputs) {
            if (input.userId() == null || input.userId().isBlank()) {
                throw new ValidationException("Participant userId cannot be blank.");
            }
            if (!seenUsers.add(input.userId())) {
                throw new ValidationException("Duplicate participant in split: " + input.userId());
            }
        }

        int count = inputs.size();
        long baseShare = totalAmountCents / count;
        long remainder = totalAmountCents % count;
        BigDecimal equalPct = BigDecimal.valueOf(100)
                .divide(BigDecimal.valueOf(count), 2, RoundingMode.HALF_UP);

        List<ExpenseSplit> splits = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            long share = baseShare + (i < remainder ? 1L : 0L);
            splits.add(new ExpenseSplit(inputs.get(i).userId(), share, equalPct));
        }
        return splits;
    }
}
