package com.sporty.jackpot.reward.factory;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.sporty.jackpot.reward.RewardType;
import com.sporty.jackpot.reward.factory.strategy.IRewardStrategy;
import org.springframework.stereotype.Component;

/**
 * Dedicated factory class for resolving the correct IRewardStrategy implementation
 * based on the ConfigType (FIXED or VARIABLE).
 */
@Component
public class RewardStrategyFactory {

    private final Map<RewardType, IRewardStrategy> rewardStrategies;

    /**
     * Spring injects all beans implementing IRewardStrategy as a List.
     * We convert this list into a Map, keyed by the strategy's ConfigType,
     * providing an efficient and type-safe lookup.
     */
    public RewardStrategyFactory(List<IRewardStrategy> rewardStrategies) {

        // Map the list of strategies using the ConfigType enum as the key
        this.rewardStrategies = rewardStrategies.stream()
                .collect(Collectors.toMap(IRewardStrategy::getType, Function.identity()));
    }

    /**
     * Retrieves the appropriate IRewardStrategy implementation.
     * @param type The type of reward configuration (FIXED, VARIABLE).
     * @return The corresponding strategy implementation.
     * @throws IllegalArgumentException if no strategy is found for the given type.
     */
    public IRewardStrategy getStrategy(RewardType type) {
        IRewardStrategy strategy = rewardStrategies.get(type);
        if (strategy == null) {
            throw new IllegalArgumentException("No Reward Strategy found for type: " + type);
        }
        return strategy;
    }
}