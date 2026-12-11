package com.smarttracker.algorithm;

import com.smarttracker.model.Category;
import com.smarttracker.model.DebtTransfer;
import com.smarttracker.model.Expense;
import com.smarttracker.model.ExpenseSplit;
import com.smarttracker.model.Settlement;
import com.smarttracker.model.SplitType;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class GreedyDebtSimplifierTest {

    private final GreedyDebtSimplifier simplifier = new GreedyDebtSimplifier();

    @Test
    void simplifiesCircularChainToZeroTransfers() {
        // Alice pays 1000 for Bob, Bob pays 1000 for Charlie, Charlie pays 1000 for Alice
        List<Expense> expenses = List.of(
                expense("e1", "alice", 1000L, List.of(split("bob", 1000L))),
                expense("e2", "bob", 1000L, List.of(split("charlie", 1000L))),
                expense("e3", "charlie", 1000L, List.of(split("alice", 1000L)))
        );

        SimplificationResult result = simplifier.simplify(
                List.of("alice", "bob", "charlie"),
                expenses,
                List.of()
        );

        assertThat(result.netBalances().values()).allMatch(v -> v == 0L);
        assertThat(result.rawTransactionCount()).isEqualTo(3);
        assertThat(result.simplifiedTransfers()).isEmpty();
        assertThat(result.transactionsSaved()).isEqualTo(3);
    }

    @Test
    void reducesMultiPayerChainUsingPriorityQueues() {
        // Alice pays 3000 split equally among A, B, C (1000 each) -> B owes A 1000, C owes A 1000
        // Bob pays 1500 split equally among A, B, C (500 each) -> A owes B 500, C owes B 500
        // Net: A = +1500, B = 0, C = -1500 -> single transfer C -> A 1500
        List<Expense> expenses = List.of(
                expense("e1", "A", 3000L, List.of(split("A", 1000L), split("B", 1000L), split("C", 1000L))),
                expense("e2", "B", 1500L, List.of(split("A", 500L), split("B", 500L), split("C", 500L)))
        );

        SimplificationResult result = simplifier.simplify(List.of("A", "B", "C"), expenses, List.of());

        assertThat(result.netBalances())
                .containsEntry("A", 1500L)
                .containsEntry("B", 0L)
                .containsEntry("C", -1500L);
        assertThat(result.rawTransactionCount()).isEqualTo(3);
        assertThat(result.simplifiedTransfers())
                .containsExactly(new DebtTransfer("C", "A", 1500L));
        assertThat(result.transactionsSaved()).isEqualTo(2);
    }

    @Test
    void settlementsReduceRemainingSimplifiedDebts() {
        List<Expense> expenses = List.of(
                expense("e1", "A", 3000L, List.of(split("A", 1000L), split("B", 1000L), split("C", 1000L)))
        );
        List<Settlement> settlements = List.of(
                new Settlement("s1", "g1", "B", "A", 1000L, "Paid cash", Instant.now())
        );

        SimplificationResult result = simplifier.simplify(List.of("A", "B", "C"), expenses, settlements);

        assertThat(result.netBalances())
                .containsEntry("A", 1000L)
                .containsEntry("B", 0L)
                .containsEntry("C", -1000L);
        assertThat(result.simplifiedTransfers())
                .containsExactly(new DebtTransfer("C", "A", 1000L));
    }

    private Expense expense(String id, String payer, long amount, List<ExpenseSplit> splits) {
        return new Expense(
                id,
                "g1",
                "Test",
                amount,
                "USD",
                Category.FOOD,
                payer,
                SplitType.EXACT,
                splits,
                LocalDate.now(),
                Instant.now()
        );
    }

    private ExpenseSplit split(String userId, long amount) {
        return new ExpenseSplit(userId, amount, null);
    }
}
