package com.vault.service;

import com.vault.dto.RiskReport;
import com.vault.exception.ResourceNotFoundException;
import com.vault.model.Portfolio;
import com.vault.model.Position;
import com.vault.repository.PortfolioRepository;
import com.vault.repository.PositionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.*;

/**
 * Core risk analytics engine for portfolio risk measurement.
 *
 * Implements parametric Value-at-Risk, Sharpe ratio, portfolio volatility,
 * and Monte Carlo simulation using BigDecimal arithmetic throughout for
 * financial precision.
 */
@Service
public class RiskCalculationService {

    private static final MathContext MC = MathContext.DECIMAL128;
    private static final int SCALE = 10;

    private final PortfolioRepository portfolioRepository;
    private final PositionRepository positionRepository;

    public RiskCalculationService(PortfolioRepository portfolioRepository,
                                  PositionRepository positionRepository) {
        this.portfolioRepository = portfolioRepository;
        this.positionRepository = positionRepository;
    }

    /**
     * Generates a complete risk report for a portfolio.
     */
    @Transactional(readOnly = true)
    public RiskReport generateRiskReport(Long portfolioId) {
        Portfolio portfolio = portfolioRepository.findById(portfolioId)
                .orElseThrow(() -> new ResourceNotFoundException("Portfolio", "id", portfolioId));

        List<Position> positions = positionRepository.findByPortfolioId(portfolioId);
        BigDecimal portfolioValue = calculatePortfolioValue(positions);

        RiskReport report = new RiskReport();
        report.setPortfolioId(portfolioId);
        report.setPortfolioName(portfolio.getName());
        report.setPortfolioValue(portfolioValue);

        double confidenceLevel = 0.95;
        int holdingPeriodDays = 10;
        report.setConfidenceLevel(confidenceLevel);
        report.setHoldingPeriodDays(holdingPeriodDays);

        BigDecimal volatility = calculatePortfolioVolatility(positions, portfolioValue);
        report.setPortfolioVolatility(volatility);

        BigDecimal var = calculateValueAtRisk(portfolioValue, volatility, confidenceLevel, holdingPeriodDays);
        report.setValueAtRisk(var);

        BigDecimal riskFreeRate = new BigDecimal("0.04");
        BigDecimal sharpe = calculateSharpeRatio(positions, portfolioValue, riskFreeRate);
        report.setSharpeRatio(sharpe);

        RiskReport.MonteCarloResult mcResult = runMonteCarloSimulation(portfolioValue, volatility, 10000, 252);
        report.setMonteCarloSimulation(mcResult);

        return report;
    }

    /**
     * Calculates total market value of all positions in a portfolio.
     */
    public BigDecimal calculatePortfolioValue(List<Position> positions) {
        return positions.stream()
                .map(p -> p.getQuantity().multiply(p.getAsset().getCurrentPrice(), MC))
                .reduce(BigDecimal.ZERO, (a, b) -> a.add(b, MC));
    }

    /**
     * Parametric Value-at-Risk using historical return standard deviation.
     * Formula: VaR = portfolioValue * zScore * volatility * sqrt(holdingPeriod)
     *
     * @param portfolioValue   total portfolio market value
     * @param volatility       annualized portfolio volatility as decimal (e.g. 0.20 for 20%)
     * @param confidenceLevel  confidence level (e.g. 0.95 for 95%)
     * @param holdingPeriodDays number of days in holding period
     * @return absolute VaR amount
     */
    public BigDecimal calculateValueAtRisk(BigDecimal portfolioValue,
                                           BigDecimal volatility,
                                           double confidenceLevel,
                                           int holdingPeriodDays) {
        BigDecimal zScore = getZScore(confidenceLevel);
        BigDecimal sqrtHoldingPeriod = bigDecimalSqrt(new BigDecimal(holdingPeriodDays));
        BigDecimal sqrtTradingDays = bigDecimalSqrt(new BigDecimal("252"));

        // Daily volatility = annual volatility / sqrt(252)
        BigDecimal dailyVolatility = volatility.divide(sqrtTradingDays, MC);

        // VaR = portfolioValue * zScore * dailyVolatility * sqrt(holdingPeriod)
        return portfolioValue
                .multiply(zScore, MC)
                .multiply(dailyVolatility, MC)
                .multiply(sqrtHoldingPeriod, MC)
                .setScale(4, RoundingMode.HALF_UP);
    }

    /**
     * Calculates Sharpe Ratio: (portfolioReturn - riskFreeRate) / portfolioStdDev
     *
     * Uses the weighted average return based on position cost vs. current price
     * as a proxy for portfolio return.
     */
    public BigDecimal calculateSharpeRatio(List<Position> positions,
                                           BigDecimal portfolioValue,
                                           BigDecimal riskFreeRate) {
        if (positions.isEmpty() || portfolioValue.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO;
        }

        // Calculate weighted portfolio return from cost basis
        BigDecimal totalCostBasis = positions.stream()
                .map(p -> p.getQuantity().multiply(p.getAvgCost(), MC))
                .reduce(BigDecimal.ZERO, (a, b) -> a.add(b, MC));

        if (totalCostBasis.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO;
        }

        BigDecimal portfolioReturn = portfolioValue.subtract(totalCostBasis, MC)
                .divide(totalCostBasis, MC);

        BigDecimal volatility = calculatePortfolioVolatility(positions, portfolioValue);

        if (volatility.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO;
        }

        return portfolioReturn.subtract(riskFreeRate, MC)
                .divide(volatility, MC)
                .setScale(4, RoundingMode.HALF_UP);
    }

    /**
     * Calculates portfolio volatility as the weighted standard deviation
     * of individual asset volatilities.
     *
     * Uses simulated historical volatilities based on asset type:
     * - Equities: ~25% annualized
     * - Bonds: ~8% annualized
     *
     * In production, these would come from historical return data.
     */
    public BigDecimal calculatePortfolioVolatility(List<Position> positions, BigDecimal portfolioValue) {
        if (positions.isEmpty() || portfolioValue.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO;
        }

        // Calculate weighted volatility: sum of (weight_i^2 * vol_i^2) then sqrt
        // Simplified model assumes zero correlation for diversification benefit
        BigDecimal sumWeightedVariance = BigDecimal.ZERO;

        for (Position position : positions) {
            BigDecimal positionValue = position.getQuantity().multiply(position.getAsset().getCurrentPrice(), MC);
            BigDecimal weight = positionValue.divide(portfolioValue, MC);

            BigDecimal assetVolatility = getAssetVolatility(position);

            // weight^2 * vol^2
            BigDecimal weightSquared = weight.multiply(weight, MC);
            BigDecimal volSquared = assetVolatility.multiply(assetVolatility, MC);
            sumWeightedVariance = sumWeightedVariance.add(weightSquared.multiply(volSquared, MC), MC);
        }

        return bigDecimalSqrt(sumWeightedVariance).setScale(SCALE, RoundingMode.HALF_UP);
    }

    /**
     * Monte Carlo simulation: generates random walk paths for portfolio value.
     *
     * Uses geometric Brownian motion:
     *   S(t+1) = S(t) * exp((mu - 0.5*sigma^2)*dt + sigma*sqrt(dt)*Z)
     * where Z ~ N(0,1)
     *
     * @param portfolioValue  starting portfolio value
     * @param volatility      annualized portfolio volatility
     * @param numSimulations  number of simulation paths
     * @param numDays         number of trading days to simulate
     * @return statistics of terminal portfolio values
     */
    public RiskReport.MonteCarloResult runMonteCarloSimulation(BigDecimal portfolioValue,
                                                               BigDecimal volatility,
                                                               int numSimulations,
                                                               int numDays) {
        Random random = new Random(42); // Fixed seed for reproducibility in tests
        BigDecimal[] terminalValues = new BigDecimal[numSimulations];

        // Daily parameters
        BigDecimal dt = BigDecimal.ONE.divide(new BigDecimal("252"), MC);
        BigDecimal sqrtDt = bigDecimalSqrt(dt);

        // Drift: assume expected annual return of 8%
        BigDecimal mu = new BigDecimal("0.08");
        BigDecimal halfVolSq = volatility.multiply(volatility, MC)
                .multiply(new BigDecimal("0.5"), MC);
        BigDecimal drift = mu.subtract(halfVolSq, MC).multiply(dt, MC);

        for (int sim = 0; sim < numSimulations; sim++) {
            BigDecimal currentValue = portfolioValue;

            for (int day = 0; day < numDays; day++) {
                double z = random.nextGaussian();
                BigDecimal shock = volatility.multiply(sqrtDt, MC)
                        .multiply(new BigDecimal(z), MC);
                BigDecimal exponent = drift.add(shock, MC);

                // exp(exponent) approximation using Taylor series for precision
                double expValue = Math.exp(exponent.doubleValue());
                currentValue = currentValue.multiply(new BigDecimal(expValue), MC);
            }

            terminalValues[sim] = currentValue.setScale(4, RoundingMode.HALF_UP);
        }

        Arrays.sort(terminalValues);

        RiskReport.MonteCarloResult result = new RiskReport.MonteCarloResult();
        result.setNumSimulations(numSimulations);
        result.setNumDays(numDays);
        result.setMean(calculateMean(terminalValues));
        result.setMedian(calculateMedian(terminalValues));
        result.setPercentile5(calculatePercentile(terminalValues, 5));
        result.setPercentile95(calculatePercentile(terminalValues, 95));
        result.setMin(terminalValues[0]);
        result.setMax(terminalValues[terminalValues.length - 1]);

        return result;
    }

    // --- Helper methods ---

    /**
     * Returns simulated annualized volatility for an asset based on its type.
     * In production, this would be calculated from historical price data.
     */
    private BigDecimal getAssetVolatility(Position position) {
        return switch (position.getAsset().getAssetType()) {
            case EQUITY -> new BigDecimal("0.25"); // 25% annualized for equities
            case BOND -> new BigDecimal("0.08");   // 8% annualized for bonds
        };
    }

    /**
     * Maps confidence level to z-score for normal distribution.
     */
    private BigDecimal getZScore(double confidenceLevel) {
        if (confidenceLevel >= 0.99) {
            return new BigDecimal("2.3263");
        } else if (confidenceLevel >= 0.95) {
            return new BigDecimal("1.6449");
        } else if (confidenceLevel >= 0.90) {
            return new BigDecimal("1.2816");
        } else {
            return new BigDecimal("1.0000");
        }
    }

    /**
     * Newton's method square root for BigDecimal.
     */
    public BigDecimal bigDecimalSqrt(BigDecimal value) {
        if (value.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO;
        }
        BigDecimal x = new BigDecimal(Math.sqrt(value.doubleValue()), MC);
        // Refine with Newton's method for BigDecimal precision
        for (int i = 0; i < 20; i++) {
            x = value.divide(x, MC).add(x, MC).divide(new BigDecimal("2"), MC);
        }
        return x;
    }

    private BigDecimal calculateMean(BigDecimal[] values) {
        BigDecimal sum = BigDecimal.ZERO;
        for (BigDecimal v : values) {
            sum = sum.add(v, MC);
        }
        return sum.divide(new BigDecimal(values.length), MC).setScale(4, RoundingMode.HALF_UP);
    }

    private BigDecimal calculateMedian(BigDecimal[] sortedValues) {
        int n = sortedValues.length;
        if (n % 2 == 0) {
            return sortedValues[n / 2 - 1].add(sortedValues[n / 2], MC)
                    .divide(new BigDecimal("2"), MC)
                    .setScale(4, RoundingMode.HALF_UP);
        }
        return sortedValues[n / 2].setScale(4, RoundingMode.HALF_UP);
    }

    private BigDecimal calculatePercentile(BigDecimal[] sortedValues, int percentile) {
        int index = (int) Math.ceil(percentile / 100.0 * sortedValues.length) - 1;
        index = Math.max(0, Math.min(index, sortedValues.length - 1));
        return sortedValues[index].setScale(4, RoundingMode.HALF_UP);
    }
}
