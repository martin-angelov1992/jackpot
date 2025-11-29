package com.sporty.jackpot.config;

import com.sporty.jackpot.contribution.ContributionType;
import com.sporty.jackpot.reward.RewardType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * In-memory DTO representing a Jackpot's static configuration loaded from application.yml.
 * This class uses Optional and nested DTOs to ensure type safety, replacing Map<String, Object>.
 */
@Data
@NoArgsConstructor
public class JackpotConfig {
    String id;
    String name;
    String description;
    BigDecimal initialPoolValue;
    ContributionConfig contribution;
    RewardConfig reward;

    /**
     * The type of strategy used for contribution (FIXED or VARIABLE).
     * This is determined during the binding process based on which nested property is present.
     */
    ContributionType contributionType;

    /**
     * The type of strategy used for reward (FIXED or VARIABLE).
     * This is determined during the binding process based on which nested property is present.
     */
    RewardType rewardType;

    /**
     * Custom setter called by Spring to determine the strategy type after binding the contribution block.
     */
    public void setContribution(ContributionConfig contribution) {
        this.contribution = contribution;
        if (contribution != null) {
            if (contribution.getFixed() != null) {
                this.contributionType = ContributionType.FIXED;
            } else if (contribution.getVariable() != null) {
                this.contributionType = ContributionType.VARIABLE;
            }
        }
    }

    /**
     * Custom setter called by Spring to determine the strategy type after binding the reward block.
     */
    public void setReward(RewardConfig reward) {
        this.reward = reward;
        if (reward != null) {
            if (reward.getFixed() != null) {
                this.rewardType = RewardType.FIXED;
            } else if (reward.getVariable() != null) {
                this.rewardType = RewardType.VARIABLE;
            }
        }
    }
}