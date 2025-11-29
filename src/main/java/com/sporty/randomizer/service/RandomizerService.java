package com.sporty.randomizer.service;

/**
 * Service interface for generating random numbers.
 * This decouples the business logic from the static Math.random() method,
 * making reward evaluation unit testable by allowing a mock implementation
 * to be injected during testing.
 */
public interface RandomizerService {

    /**
     * Generates a random double between 0.0 (inclusive) and the specified bound (exclusive).
     * @param bound The upper bound (e.g., 100.0 for a percentage roll).
     * @return A random double.
     */
    double nextDouble(double bound);
}