package com.smarttracker.strategy;

import com.smarttracker.model.ExpenseSplit;
import com.smarttracker.model.SplitType;

import java.util.List;

/**
 * Strategy interface for calculating participant shares of a shared expense.
 */
public interface SplitStrategy {
    SplitType getType();

    List<ExpenseSplit> calculateSplits(long totalAmountCents, List<SplitInput> inputs);
}
