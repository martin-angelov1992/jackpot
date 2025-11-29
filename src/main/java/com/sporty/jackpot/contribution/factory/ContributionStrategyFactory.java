package com.sporty.jackpot.contribution.factory;

import com.sporty.jackpot.contribution.ContributionType;
import com.sporty.jackpot.contribution.factory.strategy.IContributionStrategy;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Dedicated factory class for resolving the correct IContributionStrategy implementation
 * based on the ConfigType (FIXED or VARIABLE).
 */
@Component
public class ContributionStrategyFactory {

    private final Map<ContributionType, IContributionStrategy> contributionStrategies;

    /**
     * Spring injects all beans implementing IContributionStrategy as a List.
     * We convert this list into a Map, keyed by the strategy's ConfigType (using the
     * IContributionStrategy.getType() method), providing an efficient and type-safe lookup.
     */
    public ContributionStrategyFactory(List<IContributionStrategy> contributionStrategies) {

        // Map the list of strategies using the ConfigType enum as the key
        this.contributionStrategies = contributionStrategies.stream()
                .collect(Collectors.toMap(IContributionStrategy::getType, Function.identity()));
    }

    /**
     * Retrieves the appropriate IContributionStrategy implementation.
     * @param type The type of contribution configuration (FIXED, VARIABLE).
     * @return The corresponding strategy implementation.
     * @throws IllegalArgumentException if no strategy is found for the given type.
     */
    public IContributionStrategy getStrategy(ContributionType type) {
        IContributionStrategy strategy = contributionStrategies.get(type);
        if (strategy == null) {
            throw new IllegalArgumentException("No Contribution Strategy found for type: " + type);
        }
        return strategy;
    }
}