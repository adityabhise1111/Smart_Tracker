package com.smarttracker.algorithm;

import com.smarttracker.model.DebtTransfer;

import java.util.List;
import java.util.Map;

public record SimplificationResult(
        Map<String, Long> netBalances,
        List<DebtTransfer> rawPairwiseDebts,
        List<DebtTransfer> simplifiedTransfers,
        int rawTransactionCount,
        int simplifiedTransactionCount,
        int transactionsSaved
) {
}
