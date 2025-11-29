package com.sporty.jackpot.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.ConstructorBinding;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Configuration class to bind the 'jackpot' list from application.yml and immediately
 * convert it into a final Map for easy lookup by Jackpot ID.
 *
 * It uses constructor binding for immutability.
 */
@ConfigurationProperties(prefix = "jackpot")
public class JackpotProperties {

    // The final, immutable map containing all jackpot configurations, keyed by ID.
    private final Map<String, JackpotConfig> configMap;

    /**
     * Constructor for ConfigurationProperties binding.
     * Spring Boot automatically binds the YAML 'jackpot' list to the 'value' argument.
     * Renaming the parameter to 'value' ensures correct binding when the configuration
     * prefix maps directly to a List in the YAML.
     *
     * @param configs The list of JackpotConfig items bound by Spring.
     */
    @ConstructorBinding
    public JackpotProperties(List<JackpotConfig> configs) {
        if (configs == null || configs.isEmpty()) {
            // Throwing an exception on startup if critical configuration is missing.
            throw new IllegalStateException("No jackpot configuration found under the 'jackpot' prefix in application.yml");
        }

        // Transform the list into a map for O(1) lookup by ID during construction
        this.configMap = configs.stream()
                .collect(Collectors.toMap(
                        JackpotConfig::getId,
                        Function.identity(),
                        (existing, replacement) -> existing
                ));
    }

    /**
     * Retrieves the static configuration for a given Jackpot ID.
     * @param jackpotId The ID of the jackpot.
     * @return The immutable JackpotConfig object.
     * @throws IllegalArgumentException if the configuration is not found.
     */
    public JackpotConfig getConfigurationById(String jackpotId) {
        JackpotConfig config = configMap.get(jackpotId);
        if (config == null) {
            throw new IllegalArgumentException("Jackpot configuration not found for ID: " + jackpotId);
        }
        return config;
    }
}