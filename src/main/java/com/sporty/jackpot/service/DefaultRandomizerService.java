package com.sporty.jackpot.service;

import com.sporty.randomizer.service.RandomizerService;
import org.springframework.stereotype.Service;

/**
 * Production implementation of the RandomizerService using standard Java Math.random().
 */
@Service
public class DefaultRandomizerService implements RandomizerService {

    /**
     * Generates a random double between 0.0 (inclusive) and the specified bound (exclusive).
     * @param bound The upper bound.
     * @return A random double.
     */
    @Override
    public double nextDouble(double bound) {
        return Math.random() * bound;
    }
}