package com.smarttracker.strategy;

import com.smarttracker.exception.ValidationException;
import com.smarttracker.model.SplitType;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Component
public class SplitStrategyFactory {
    private final Map<SplitType, SplitStrategy> strategies = new EnumMap<>(SplitType.class);

    public SplitStrategyFactory(List<SplitStrategy> strategyList) {
        for (SplitStrategy strategy : strategyList) {
            strategies.put(strategy.getType(), strategy);
        }
    }

    public SplitStrategy getStrategy(SplitType splitType) {
        if (splitType == null || !strategies.containsKey(splitType)) {
            throw new ValidationException("Unsupported split type: " + splitType);
        }
        return strategies.get(splitType);
    }
}
