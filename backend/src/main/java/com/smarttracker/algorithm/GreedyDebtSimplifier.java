package com.smarttracker.algorithm;

import com.smarttracker.model.DebtTransfer;
import com.smarttracker.model.Expense;
import com.smarttracker.model.ExpenseSplit;
import com.smarttracker.model.Settlement;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.TreeSet;

/**
 * Greedy debt-simplification engine using HashMap for O(1) balance accumulation
 * and two max-PriorityQueues (creditors & debtors) to minimize total settlements.
 */
@Component
public class GreedyDebtSimplifier implements DebtSimplifier {

    private static final Comparator<BalanceNode> MAX_AMOUNT_THEN_ID =
            Comparator.comparingLong(BalanceNode::amountCents).reversed()
                    .thenComparing(BalanceNode::userId);

    @Override
    public SimplificationResult simplify(
            Collection<String> memberIds,
            List<Expense> expenses,
            List<Settlement> settlements) {

        HashMap<String, Long> netBalances = new HashMap<>();
        if (memberIds != null) {
            for (String memberId : memberIds) {
                netBalances.put(memberId, 0L);
            }
        }

        // Pairwise directed ledger: pairwise.get(debtor).get(creditor) = amount owed before global simplification
        HashMap<String, HashMap<String, Long>> pairwise = new HashMap<>();

        if (expenses != null) {
            for (Expense expense : expenses) {
                String payer = expense.getPaidByUserId();
                netBalances.merge(payer, expense.getAmountCents(), Long::sum);

                if (expense.getSplits() != null) {
                    for (ExpenseSplit split : expense.getSplits()) {
                        String participant = split.getUserId();
                        long share = split.getAmountCents();
                        netBalances.merge(participant, -share, Long::sum);

                        if (!participant.equals(payer) && share > 0) {
                            addPairwiseDebt(pairwise, participant, payer, share);
                        }
                    }
                }
            }
        }

        if (settlements != null) {
            for (Settlement settlement : settlements) {
                String from = settlement.getFromUserId();
                String to = settlement.getToUserId();
                long amount = settlement.getAmountCents();
                if (amount <= 0 || from.equals(to)) {
                    continue;
                }
                netBalances.merge(from, amount, Long::sum);
                netBalances.merge(to, -amount, Long::sum);
                addPairwiseDebt(pairwise, to, from, amount);
            }
        }

        List<DebtTransfer> rawPairwiseDebts = extractRawPairwiseDebts(pairwise);

        PriorityQueue<BalanceNode> creditors = new PriorityQueue<>(MAX_AMOUNT_THEN_ID);
        PriorityQueue<BalanceNode> debtors = new PriorityQueue<>(MAX_AMOUNT_THEN_ID);

        for (Map.Entry<String, Long> entry : netBalances.entrySet()) {
            long balance = entry.getValue();
            if (balance > 0) {
                creditors.offer(new BalanceNode(entry.getKey(), balance));
            } else if (balance < 0) {
                debtors.offer(new BalanceNode(entry.getKey(), -balance));
            }
        }

        List<DebtTransfer> simplifiedTransfers = new ArrayList<>();
        while (!creditors.isEmpty() && !debtors.isEmpty()) {
            BalanceNode creditor = creditors.poll();
            BalanceNode debtor = debtors.poll();

            long settledAmount = Math.min(creditor.amountCents(), debtor.amountCents());
            simplifiedTransfers.add(new DebtTransfer(debtor.userId(), creditor.userId(), settledAmount));

            long remainingCredit = creditor.amountCents() - settledAmount;
            long remainingDebt = debtor.amountCents() - settledAmount;

            if (remainingCredit > 0) {
                creditors.offer(new BalanceNode(creditor.userId(), remainingCredit));
            }
            if (remainingDebt > 0) {
                debtors.offer(new BalanceNode(debtor.userId(), remainingDebt));
            }
        }

        int rawCount = rawPairwiseDebts.size();
        int simplifiedCount = simplifiedTransfers.size();
        int saved = Math.max(0, rawCount - simplifiedCount);

        return new SimplificationResult(
                netBalances,
                rawPairwiseDebts,
                simplifiedTransfers,
                rawCount,
                simplifiedCount,
                saved
        );
    }

    private void addPairwiseDebt(
            HashMap<String, HashMap<String, Long>> pairwise,
            String from,
            String to,
            long amount) {
        pairwise.computeIfAbsent(from, k -> new HashMap<>())
                .merge(to, amount, Long::sum);
    }

    private List<DebtTransfer> extractRawPairwiseDebts(HashMap<String, HashMap<String, Long>> pairwise) {
        TreeSet<String> nodes = new TreeSet<>(pairwise.keySet());
        for (HashMap<String, Long> targets : pairwise.values()) {
            nodes.addAll(targets.keySet());
        }

        List<String> ordered = new ArrayList<>(nodes);
        List<DebtTransfer> rawDebts = new ArrayList<>();
        for (int i = 0; i < ordered.size(); i++) {
            for (int j = i + 1; j < ordered.size(); j++) {
                String u = ordered.get(i);
                String v = ordered.get(j);
                long uOwesV = pairwise.getOrDefault(u, new HashMap<>()).getOrDefault(v, 0L);
                long vOwesU = pairwise.getOrDefault(v, new HashMap<>()).getOrDefault(u, 0L);
                long net = uOwesV - vOwesU;
                if (net > 0) {
                    rawDebts.add(new DebtTransfer(u, v, net));
                } else if (net < 0) {
                    rawDebts.add(new DebtTransfer(v, u, -net));
                }
            }
        }
        return rawDebts;
    }
}
