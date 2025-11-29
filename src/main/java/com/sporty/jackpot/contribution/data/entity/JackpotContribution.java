package com.sporty.jackpot.contribution.data.entity;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class JackpotContribution {
    @Id
    // i. Bet ID (Simulated)
    private String betId;
    // ii. User ID (Simulated)
    private String userId;
    // iii. Jackpot ID (Simulated)
    private String jackpotId;
    // iv. Stake Amount
    private BigDecimal stakeAmount;
    // v. Contribution Amount (Amount added to the pool by this specific bet)
    private BigDecimal contributionAmount;
    // vi. Current Jackpot Amount (Total pool value immediately after this bet)
    private BigDecimal currentJackpotAmount;
    // vii. Created At Date
    private LocalDateTime createdAt;
}