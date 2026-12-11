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
public class PercentageSplitStrategy implements SplitStrategy {

    private static final BigDecimal HUNDRED = new BigDecimal("100");

    @Override
    public SplitType getType() {
        return SplitType.PERCENTAGE;
    }

    @Override
    public List<ExpenseSplit> calculateSplits(long totalAmountCents, List<SplitInput> inputs) {
        if (totalAmountCents <= 0) {
            throw new ValidationException("Expense amount must be greater than zero.");
        }
        if (inputs == null || inputs.isEmpty()) {
            throw new ValidationException("At least one participant is required for a percentage split.");
        }

        Set<String> seenUsers = new HashSet<>();
        BigDecimal totalPercentage = BigDecimal.ZERO;
        List<ExpenseSplit> splits = new ArrayList<>(inputs.size());
        long assignedCents = 0L;
        int largestIdx = 0;

        for (int i = 0; i < inputs.size(); i++) {
            SplitInput input = inputs.get(i);
            if (input.userId() == null || input.userId().isBlank()) {
                throw new ValidationException("Participant userId cannot be blank.");
            }
            if (!seenUsers.add(input.userId())) {
                throw new ValidationException("Duplicate participant in split: " + input.userId());
            }
            if (input.percentage() == null || input.percentage().compareTo(BigDecimal.ZERO) < 0) {
                throw new ValidationException("Percentage must be >= 0 for user: " + input.userId());
            }

            BigDecimal pct = input.percentage();
            totalPercentage = totalPercentage.add(pct);

            long shareCents = BigDecimal.valueOf(totalAmountCents)
                    .multiply(pct)
                    .divide(HUNDRED, 0, RoundingMode.HALF_UP)
                    .longValueExact();

            assignedCents += shareCents;
            if (shareCents > (splits.isEmpty() ? -1 : splits.get(largestIdx).getAmountCents())) {
                largestIdx = i;
            }
            splits.add(new ExpenseSplit(input.userId(), shareCents, pct.setScale(2, RoundingMode.HALF_UP)));
        }

        if (totalPercentage.subtract(HUNDRED).abs().compareTo(new BigDecimal("0.01")) > 0) {
            throw new ValidationException("Split percentages must sum to 100%, got: " + totalPercentage);
        }

        long delta = totalAmountCents - assignedCents;
        if (delta != 0) {
            ExpenseSplit target = splits.get(largestIdx);
            target.setAmountCents(target.getAmountCents() + delta);
        }
        return splits;
    }
}
