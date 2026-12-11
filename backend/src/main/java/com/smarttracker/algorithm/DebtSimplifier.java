package com.smarttracker.algorithm;

import com.smarttracker.model.Expense;
import com.smarttracker.model.Settlement;

import java.util.Collection;
import java.util.List;

public interface DebtSimplifier {
    SimplificationResult simplify(Collection<String> memberIds, List<Expense> expenses, List<Settlement> settlements);
}
