package com.sporty.jackpot.contribution.factory.strategy;

import com.sporty.jackpot.config.JackpotConfig;
import com.sporty.jackpot.contribution.ContributionType;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Component
public class FixedContributionStrategy implements IContributionStrategy {

    @Override
    public BigDecimal calculate(BigDecimal betAmount, BigDecimal currentPool, JackpotConfig jackpotConfig) {
        return betAmount.multiply(jackpotConfig.getContribution().getFixed().getAmountPerStake())
                .setScale(2, RoundingMode.HALF_UP);
    }

    @Override
    public ContributionType getType() {
        return ContributionType.FIXED;
    }
}