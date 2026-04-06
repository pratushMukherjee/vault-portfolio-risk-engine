package com.vault.service;

import com.vault.dto.TradeRequest;
import com.vault.dto.TradeResponse;
import com.vault.model.Asset;
import com.vault.model.Portfolio;
import com.vault.model.Position;
import com.vault.model.User;
import com.vault.model.enums.AssetType;
import com.vault.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class TradeServiceTest {

    @Autowired
    private TradeService tradeService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PortfolioRepository portfolioRepository;

    @Autowired
    private AssetRepository assetRepository;

    @Autowired
    private PositionRepository positionRepository;

    @Autowired
    private TradeRepository tradeRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private User testUser;
    private Portfolio testPortfolio;
    private Asset testAsset;

    @BeforeEach
    void setUp() {
        tradeRepository.deleteAll();
        positionRepository.deleteAll();
        portfolioRepository.deleteAll();
        assetRepository.deleteAll();
        userRepository.deleteAll();

        testUser = new User("tradeuser", passwordEncoder.encode("password"), "TRADER");
        userRepository.save(testUser);

        testPortfolio = new Portfolio("Trade Test Portfolio", testUser);
        portfolioRepository.save(testPortfolio);

        testAsset = new Asset("AAPL", "Apple Inc.", AssetType.EQUITY, new BigDecimal("175.0000"));
        assetRepository.save(testAsset);
    }

    @Test
    void executeBuyTrade_CreatesPositionAndRecordsTrade() {
        TradeRequest request = new TradeRequest("AAPL", "BUY", new BigDecimal("50.0000"), new BigDecimal("175.0000"));

        TradeResponse response = tradeService.executeTrade(testPortfolio.getId(), "tradeuser", request);

        assertNotNull(response.getId());
        assertEquals("AAPL", response.getSymbol());
        assertEquals("BUY", response.getTradeType());
        assertEquals(0, new BigDecimal("50.0000").compareTo(response.getQuantity()));
        assertEquals(0, new BigDecimal("175.0000").compareTo(response.getPrice()));

        // Verify position was created
        Position position = positionRepository
                .findByPortfolioIdAndAssetId(testPortfolio.getId(), testAsset.getId())
                .orElseThrow();
        assertEquals(0, new BigDecimal("50.0000").compareTo(position.getQuantity()));
        assertEquals(0, new BigDecimal("175.0000").compareTo(position.getAvgCost()));
    }

    @Test
    void executeSellTrade_WithInsufficientQuantity_ThrowsException() {
        // First buy some shares
        TradeRequest buyRequest = new TradeRequest("AAPL", "BUY", new BigDecimal("10.0000"), new BigDecimal("175.0000"));
        tradeService.executeTrade(testPortfolio.getId(), "tradeuser", buyRequest);

        // Try to sell more than we own
        TradeRequest sellRequest = new TradeRequest("AAPL", "SELL", new BigDecimal("20.0000"), new BigDecimal("180.0000"));

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () ->
                tradeService.executeTrade(testPortfolio.getId(), "tradeuser", sellRequest));

        assertTrue(exception.getMessage().contains("Insufficient quantity"));
    }
}
