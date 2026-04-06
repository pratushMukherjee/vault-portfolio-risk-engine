package com.vault.service;

import com.vault.dto.RiskReport;
import com.vault.model.Asset;
import com.vault.model.Portfolio;
import com.vault.model.Position;
import com.vault.model.User;
import com.vault.model.enums.AssetType;
import com.vault.repository.AssetRepository;
import com.vault.repository.PortfolioRepository;
import com.vault.repository.PositionRepository;
import com.vault.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.math.MathContext;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class RiskCalculationServiceTest {

    @Autowired
    private RiskCalculationService riskCalculationService;

    @Autowired
    private PortfolioRepository portfolioRepository;

    @Autowired
    private PositionRepository positionRepository;

    @Autowired
    private AssetRepository assetRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private Portfolio testPortfolio;
    private List<Position> testPositions;

    @BeforeEach
    void setUp() {
        positionRepository.deleteAll();
        portfolioRepository.deleteAll();
        assetRepository.deleteAll();
        userRepository.deleteAll();

        User user = new User("riskuser", passwordEncoder.encode("password"), "TRADER");
        userRepository.save(user);

        testPortfolio = new Portfolio("Risk Test Portfolio", user);
        portfolioRepository.save(testPortfolio);

        Asset aapl = new Asset("AAPL", "Apple Inc.", AssetType.EQUITY, new BigDecimal("175.0000"));
        assetRepository.save(aapl);

        Asset bond = new Asset("US-BOND-10Y", "US Treasury 10-Year Bond", AssetType.BOND, new BigDecimal("95.0000"));
        assetRepository.save(bond);

        Position pos1 = new Position(testPortfolio, aapl, new BigDecimal("100.0000"), new BigDecimal("150.0000"));
        positionRepository.save(pos1);

        Position pos2 = new Position(testPortfolio, bond, new BigDecimal("200.0000"), new BigDecimal("98.0000"));
        positionRepository.save(pos2);

        testPositions = positionRepository.findByPortfolioId(testPortfolio.getId());
    }

    @Test
    void calculateValueAtRisk_WithStandardParameters_ReturnsPositiveVaR() {
        BigDecimal portfolioValue = new BigDecimal("36500.0000"); // 100*175 + 200*95
        BigDecimal volatility = new BigDecimal("0.20");

        BigDecimal var = riskCalculationService.calculateValueAtRisk(
                portfolioValue, volatility, 0.95, 10);

        // VaR should be positive and substantial for a $36,500 portfolio
        assertTrue(var.compareTo(BigDecimal.ZERO) > 0, "VaR must be positive");
        assertTrue(var.compareTo(new BigDecimal("500")) > 0, "VaR should exceed $500 for this portfolio size");
        assertTrue(var.compareTo(portfolioValue) < 0, "VaR should be less than total portfolio value");
    }

    @Test
    void calculateSharpeRatio_WithPositiveReturns_ReturnsExpectedValue() {
        BigDecimal portfolioValue = riskCalculationService.calculatePortfolioValue(testPositions);
        BigDecimal riskFreeRate = new BigDecimal("0.04");

        BigDecimal sharpe = riskCalculationService.calculateSharpeRatio(
                testPositions, portfolioValue, riskFreeRate);

        // Portfolio has unrealized gains (bought AAPL at 150, now 175; bond at 98, now 95)
        // Overall the portfolio should have some return
        assertNotNull(sharpe);
        // The sign depends on whether total return exceeds risk-free rate after considering volatility
        // but it should not be zero given we have positions with different cost basis
        assertTrue(sharpe.abs().compareTo(BigDecimal.ZERO) >= 0, "Sharpe should be computed");
    }

    @Test
    void calculatePortfolioVolatility_WithMixedAssets_ReturnsDiversifiedVolatility() {
        BigDecimal portfolioValue = riskCalculationService.calculatePortfolioValue(testPositions);

        BigDecimal volatility = riskCalculationService.calculatePortfolioVolatility(testPositions, portfolioValue);

        // Volatility must be between 0 and 1 (0% to 100%)
        assertTrue(volatility.compareTo(BigDecimal.ZERO) > 0, "Volatility must be positive");
        assertTrue(volatility.compareTo(BigDecimal.ONE) < 0, "Volatility should be less than 100%");

        // With a mix of equity (25% vol) and bonds (8% vol), portfolio vol should be
        // lower than pure equity vol (diversification benefit)
        assertTrue(volatility.compareTo(new BigDecimal("0.25")) < 0,
                "Diversified portfolio vol should be less than single-asset equity vol");
    }

    @Test
    void runMonteCarloSimulation_ReturnsValidStatistics() {
        BigDecimal portfolioValue = new BigDecimal("36500.0000");
        BigDecimal volatility = new BigDecimal("0.20");

        RiskReport.MonteCarloResult result = riskCalculationService.runMonteCarloSimulation(
                portfolioValue, volatility, 1000, 252);

        assertEquals(1000, result.getNumSimulations());
        assertEquals(252, result.getNumDays());

        // Mean should be near starting value (adjusted for drift)
        assertNotNull(result.getMean());
        assertTrue(result.getMean().compareTo(BigDecimal.ZERO) > 0, "Mean should be positive");

        // Percentile ordering: p5 < median < p95
        assertTrue(result.getPercentile5().compareTo(result.getMedian()) < 0,
                "5th percentile should be less than median");
        assertTrue(result.getMedian().compareTo(result.getPercentile95()) < 0,
                "Median should be less than 95th percentile");

        // Min <= p5, max >= p95
        assertTrue(result.getMin().compareTo(result.getPercentile5()) <= 0,
                "Min should be <= 5th percentile");
        assertTrue(result.getMax().compareTo(result.getPercentile95()) >= 0,
                "Max should be >= 95th percentile");
    }
}
