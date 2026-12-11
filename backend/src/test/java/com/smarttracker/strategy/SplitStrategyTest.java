package com.smarttracker.strategy;

import com.smarttracker.exception.ValidationException;
import com.smarttracker.model.ExpenseSplit;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SplitStrategyTest {

    private final EqualSplitStrategy equalStrategy = new EqualSplitStrategy();
    private final ExactSplitStrategy exactStrategy = new ExactSplitStrategy();
    private final PercentageSplitStrategy percentageStrategy = new PercentageSplitStrategy();

    @Test
    void equalSplitDistributesRemainderCentsDeterministically() {
        List<SplitInput> inputs = List.of(
                new SplitInput("u1", null, null),
                new SplitInput("u2", null, null),
                new SplitInput("u3", null, null)
        );

        List<ExpenseSplit> splits = equalStrategy.calculateSplits(1000L, inputs);

        assertThat(splits).extracting(ExpenseSplit::getAmountCents)
                .containsExactly(334L, 333L, 333L);
        assertThat(splits.stream().mapToLong(ExpenseSplit::getAmountCents).sum())
                .isEqualTo(1000L);
    }

    @Test
    void exactSplitValidatesExactTotal() {
        List<SplitInput> valid = List.of(
                new SplitInput("u1", 600L, null),
                new SplitInput("u2", 400L, null)
        );
        List<ExpenseSplit> splits = exactStrategy.calculateSplits(1000L, valid);
        assertThat(splits).extracting(ExpenseSplit::getAmountCents).containsExactly(600L, 400L);

        List<SplitInput> invalid = List.of(
                new SplitInput("u1", 600L, null),
                new SplitInput("u2", 300L, null)
        );
        assertThatThrownBy(() -> exactStrategy.calculateSplits(1000L, invalid))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("sum to total expense");
    }

    @Test
    void percentageSplitHandlesRoundingDeltaAndValidates100Percent() {
        List<SplitInput> inputs = List.of(
                new SplitInput("u1", null, new BigDecimal("33.33")),
                new SplitInput("u2", null, new BigDecimal("33.33")),
                new SplitInput("u3", null, new BigDecimal("33.34"))
        );

        List<ExpenseSplit> splits = percentageStrategy.calculateSplits(1000L, inputs);
        assertThat(splits.stream().mapToLong(ExpenseSplit::getAmountCents).sum())
                .isEqualTo(1000L);

        List<SplitInput> invalid = List.of(
                new SplitInput("u1", null, new BigDecimal("50")),
                new SplitInput("u2", null, new BigDecimal("40"))
        );
        assertThatThrownBy(() -> percentageStrategy.calculateSplits(1000L, invalid))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("100%");
    }
}
