package com.vault.service;

import com.vault.model.Asset;
import com.vault.repository.AssetRepository;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.Random;

/**
 * External pricing service with circuit breaker and retry resilience patterns.
 *
 * Simulates fetching real-time prices from an external market data API.
 * In production, this would call Bloomberg, Refinitiv, or another data vendor.
 */
@Service
public class PricingService {

    private static final Logger log = LoggerFactory.getLogger(PricingService.class);
    private static final MathContext MC = MathContext.DECIMAL128;

    private final AssetRepository assetRepository;
    private final Random random = new Random();

    // Configurable failure simulation for testing circuit breaker
    private boolean simulateFailure = false;

    public PricingService(AssetRepository assetRepository) {
        this.assetRepository = assetRepository;
    }

    /**
     * Fetches the current market price for a given symbol.
     * Protected by circuit breaker and retry patterns.
     *
     * @param symbol the ticker symbol
     * @return current market price
     */
    @CircuitBreaker(name = "pricingService", fallbackMethod = "fallbackPrice")
    @Retry(name = "pricingService")
    public BigDecimal fetchCurrentPrice(String symbol) {
        log.info("Fetching current price for symbol: {}", symbol);

        if (simulateFailure) {
            throw new RuntimeException("External pricing service unavailable");
        }

        // Simulate external API call: fetch stored price with small random variation
        Asset asset = assetRepository.findBySymbol(symbol)
                .orElseThrow(() -> new RuntimeException("Unknown symbol: " + symbol));

        // Simulate small market movement (-1% to +1%)
        double variation = 1.0 + (random.nextDouble() * 0.02 - 0.01);
        BigDecimal newPrice = asset.getCurrentPrice()
                .multiply(new BigDecimal(variation), MC)
                .setScale(4, RoundingMode.HALF_UP);

        // Update stored price
        asset.setCurrentPrice(newPrice);
        assetRepository.save(asset);

        return newPrice;
    }

    /**
     * Fallback method when the circuit breaker is open or all retries fail.
     * Returns the last known price from the database.
     */
    public BigDecimal fallbackPrice(String symbol, Throwable t) {
        log.warn("Circuit breaker fallback for symbol {}: {}", symbol, t.getMessage());

        return assetRepository.findBySymbol(symbol)
                .map(Asset::getCurrentPrice)
                .orElse(BigDecimal.ZERO);
    }

    public void setSimulateFailure(boolean simulateFailure) {
        this.simulateFailure = simulateFailure;
    }

    public boolean isSimulateFailure() {
        return simulateFailure;
    }
}
