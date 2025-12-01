# 💰 Jackpot Service

This repository hosts the core backend service for the Jackpot system. It is responsible for managing the central jackpot pool, calculating player contributions based on placed bets, and dynamically determining the win probability for a player based on the current pool size.

The system uses a Strategy Pattern implementation, allowing for flexible configuration of contribution and reward logic via application properties.

## 📋 Prerequisites

Before running the application, ensure you have the following installed and configured on your system:

| Dependency | Minimum Version | Notes |
| :--- | :--- | :--- |
| **Java Development Kit (JDK)** | 17 | Essential for running Spring Boot 3.x applications. |
| **Maven** | 3.6+ | Used for building and dependency management. |
| **Apache Kafka** | 2.x+ | Used for consuming `BetPlacedEvent` messages. |

## 🛠️ Technology Stack

* **Language:** Java 17+
* **Framework:** Spring Boot 3
* **Data Persistence:** H2 (via JPA/Hibernate)
* **Messaging:** Apache Kafka (for consuming `BetPlacedEvent`s)
* **Build Tool:** Maven

## 🛠️ Build and Setup

### 1. Clone the Repository and Run the Project

```bash
git clone [https://github.com/martin-angelov1992/jackpot.git](https://github.com/martin-angelov1992/jackpot.git)
cd jackpot

mvn spring-boot:run

`````

# Manual Testing Guide for Jackpot Service Endpoints

This guide outlines how to manually test the Jackpot Service's core functionalities using its REST API endpoints. This assumes the service is running locally (e.g., via mvn spring-boot:run). You can use http://localhost:8080/swagger-ui/index.html

## 1. Triggering a Bet Event (Simulating Kafka)

* Endpoint: POST /jackpot/api/v1/bet/process
* Purpose: Simulates a user placing a bet to calculate their contribution and potential win.

### Example Request Body (JSON to Copy-Paste)
```
{
    "betId": "B-TEST-001",
    "jackpotId": "JP-FIXED-FIXED",
    "userId": "User-A-123",
    "betAmount": 100.00,
}
```

### Example cURL Command (Copy-Paste)
```
curl -X 'POST' \
  'http://localhost:8080/api/v1/bet/publish' \
  -H 'accept: text/plain' \
  -H 'Content-Type: application/json' \
  -d '{
  "betId": "BET-XYZ-12345",
  "userId": "USER-7890",
  "jackpotId": "JP-FIXED-FIXED",
  "betAmount": 10.5
}'
```

You should get 202 response

After each publish call, run GET /api/v1/jackpot/evaluate/{betId}.

### Observation Point: Even if the pool is large, the evaluate endpoint will still have a random check. To confirm the strategy is working:

Monitor the time it takes to get a "WIN" status as the pool size increases. Wins should become extremely frequent as the pool nears the Pool Limit.

If possible, check logs: The logs for the JackpotService should output the calculated winChancePercentage before the random check, allowing direct validation against the table above.

## ✨ Core Features

### 1. Incremental and Variable Pool Logic

Both Contribution and Reward calculations are based on the **incremental size** of the jackpot pool, starting from a configured initial seed value. This allows for dynamic adjustments in player economics.

The key strategies implement the following logic:

#### A. Variable Contribution Strategy

The amount a player contributes decreases as the pool gets closer to a predefined threshold. This encourages more contributions when the pool is 'low' (closer to the initial seed) and reduces the contribution load on high pools.

* **Configuration Input (0-100%):** `Base Percentage`, `Pool Threshold`, `Initial Pool Value`
* **Formula:**
    $$\text{Contribution} = \text{Bet} \times \text{Base Ratio} \times \left(1 - \frac{\text{Current Pool} - \text{Initial Pool}}{\text{Threshold} - \text{Initial Pool}}\right)$$

#### B. Variable Reward Strategy

The chance for a player to win the jackpot increases as the pool grows, ensuring that the reward probability scales dynamically up to 100% at the Pool Limit.

* **Configuration Input (0-100%):** `Base Chance`, `Pool Limit`, `Initial Pool Value`
* **Formula:**
    $$\text{Win Chance} = \text{Base Chance} + (100\\% - \text{Base Chance}) \times \left(\frac{\text{Current Pool} - \text{Initial Pool}}{\text{Pool Limit} - \text{Initial Pool}}\right)$$

### 2. Strategy Pattern Implementation

The core logic (Contribution and Reward) is decoupled from the business service using a Strategy Pattern.

* **`IContributionStrategy`** and **`IRewardStrategy`** interfaces define the contract.
* **`ContributionStrategyFactory`** and **`RewardStrategyFactory`** look up and instantiate the correct strategy implementation (e.g., `VariableContributionStrategy` or `FixedContributionStrategy`) based on the configuration in `JackpotConfig`. 
* The system can easily be extended with new logic (e.g., Tiered or Time-based strategies) by simply adding new concrete strategy classes and updating the configuration. 


### 3. Asynchronous and Synchronous Processing

* **Contribution:** Handled asynchronously via a Kafka Listener (`BetPlacedEvent`). When a bet is placed, the service calculates the contribution, updates the in-memory pool, and persists the contribution record.
* **Reward/Win Chance:** Calculated synchronously when required by the front-end or a dedicated reward service. This ensures real-time accuracy based on the latest pool state.

## ⚙️ Configuration

The service relies on a comprehensive `JackpotConfig` object, typically sourced from a configuration service or `application.yml`. Key configurable parameters include:

```yaml
jackpot:
  configs:
    # 1. FIXED CONTRIBUTION / FIXED REWARD (NON-PROGRESSIVE)
    - id: JP-FIXED-FIXED
      name: "Standard Fixed Payout"
      description: "Fixed contribution keeps the payout healthy."
      initial-pool-value: 100.00

      contribution:
        fixed:
          amount-per-stake: 0.10

      reward:
        fixed:
          # REQUIRED FOR FIXED REWARDS: This is the exact, static prize amount paid.
          base-chance: 2

    # 2. FIXED CONTRIBUTION / VARIABLE REWARD (PROGRESSIVE)
    # The prize is the current dynamic pool value, capped by pool-limit.
    - id: JP-FIXED-VARIABLE
      name: "Mini Progressive Pool"
      description: "Winner takes the current dynamic pool value."
      initial-pool-value: 1000.00

      contribution:
        fixed:
          amount-per-stake: 0.10

      reward:
        variable:
          # This defines the maximum pool size that triggers 100% chance
          pool-limit: 10000.00
          # The minimum win chance when the pool is at 0 (e.g., 0.5%)
          base-chance: 0.5

    # 3. VARIABLE CONTRIBUTION / FIXED REWARD (NON-PROGRESSIVE)
    - id: JP-VARIABLE-FIXED
      name: "Mid-Tier Fixed Payout"
      description: "Variable contribution ensures the fixed payout reserve is healthy."
      initial-pool-value: 5000.00

      contribution:
        variable:
          # The maximum percentage of the stake to contribute (e.g., 3%)
          base-percentage: 3
          # The pool size where the contribution rate drops to zero
          pool-threshold: 8000.00

      reward:
        fixed:
          base-chance: 0.1

    # 4. VARIABLE CONTRIBUTION / VARIABLE REWARD (PROGRESSIVE)
    # The prize is the current dynamic pool value, capped by pool-limit.
    - id: JP-VARIABLE-VARIABLE
      name: "Mega Progressive Pool"
      description: "Standard progressive jackpot with an increasing win chance."
      initial-pool-value: 10000.00

      contribution:
        variable:
          # The maximum percentage of the stake to contribute (e.g., 5%)
          base-percentage: 5
          # The pool size where the contribution rate drops to zero
          pool-threshold: 25000.00

      reward:
        variable:
          # This defines the maximum pool size that triggers 100% chance
          pool-limit: 50000.00
          # The minimum win chance when the pool is at 0 (e.g., 0.1%)
          base-chance: 0.1
