package com.vault.service;

import com.vault.model.Asset;
import com.vault.model.enums.AssetType;
import com.vault.repository.AssetRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class PricingServiceTest {

    @Autowired
    private PricingService pricingService;

    @Autowired
    private AssetRepository assetRepository;

    @BeforeEach
    void setUp() {
        assetRepository.deleteAll();
        pricingService.setSimulateFailure(false);

        Asset aapl = new Asset("AAPL", "Apple Inc.", AssetType.EQUITY, new BigDecimal("175.0000"));
        assetRepository.save(aapl);
    }

    @Test
    void fetchCurrentPrice_WhenServiceAvailable_ReturnsPriceNearCurrentValue() {
        BigDecimal price = pricingService.fetchCurrentPrice("AAPL");

        assertNotNull(price);
        assertTrue(price.compareTo(BigDecimal.ZERO) > 0, "Price must be positive");

        // Price should be within ~2% of the current price (175)
        BigDecimal lowerBound = new BigDecimal("172.0");
        BigDecimal upperBound = new BigDecimal("178.0");
        assertTrue(price.compareTo(lowerBound) >= 0 && price.compareTo(upperBound) <= 0,
                "Price " + price + " should be within realistic range of 175 (between " + lowerBound + " and " + upperBound + ")");
    }
}
