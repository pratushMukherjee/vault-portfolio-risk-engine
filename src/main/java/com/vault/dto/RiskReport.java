package com.vault.dto;

import java.math.BigDecimal;

public class RiskReport {

    private Long portfolioId;
    private String portfolioName;
    private BigDecimal portfolioValue;
    private BigDecimal valueAtRisk;
    private double confidenceLevel;
    private int holdingPeriodDays;
    private BigDecimal sharpeRatio;
    private BigDecimal portfolioVolatility;
    private MonteCarloResult monteCarloSimulation;

    public RiskReport() {
    }

    public Long getPortfolioId() {
        return portfolioId;
    }

    public void setPortfolioId(Long portfolioId) {
        this.portfolioId = portfolioId;
    }

    public String getPortfolioName() {
        return portfolioName;
    }

    public void setPortfolioName(String portfolioName) {
        this.portfolioName = portfolioName;
    }

    public BigDecimal getPortfolioValue() {
        return portfolioValue;
    }

    public void setPortfolioValue(BigDecimal portfolioValue) {
        this.portfolioValue = portfolioValue;
    }

    public BigDecimal getValueAtRisk() {
        return valueAtRisk;
    }

    public void setValueAtRisk(BigDecimal valueAtRisk) {
        this.valueAtRisk = valueAtRisk;
    }

    public double getConfidenceLevel() {
        return confidenceLevel;
    }

    public void setConfidenceLevel(double confidenceLevel) {
        this.confidenceLevel = confidenceLevel;
    }

    public int getHoldingPeriodDays() {
        return holdingPeriodDays;
    }

    public void setHoldingPeriodDays(int holdingPeriodDays) {
        this.holdingPeriodDays = holdingPeriodDays;
    }

    public BigDecimal getSharpeRatio() {
        return sharpeRatio;
    }

    public void setSharpeRatio(BigDecimal sharpeRatio) {
        this.sharpeRatio = sharpeRatio;
    }

    public BigDecimal getPortfolioVolatility() {
        return portfolioVolatility;
    }

    public void setPortfolioVolatility(BigDecimal portfolioVolatility) {
        this.portfolioVolatility = portfolioVolatility;
    }

    public MonteCarloResult getMonteCarloSimulation() {
        return monteCarloSimulation;
    }

    public void setMonteCarloSimulation(MonteCarloResult monteCarloSimulation) {
        this.monteCarloSimulation = monteCarloSimulation;
    }

    public static class MonteCarloResult {
        private int numSimulations;
        private int numDays;
        private BigDecimal mean;
        private BigDecimal median;
        private BigDecimal percentile5;
        private BigDecimal percentile95;
        private BigDecimal min;
        private BigDecimal max;

        public int getNumSimulations() {
            return numSimulations;
        }

        public void setNumSimulations(int numSimulations) {
            this.numSimulations = numSimulations;
        }

        public int getNumDays() {
            return numDays;
        }

        public void setNumDays(int numDays) {
            this.numDays = numDays;
        }

        public BigDecimal getMean() {
            return mean;
        }

        public void setMean(BigDecimal mean) {
            this.mean = mean;
        }

        public BigDecimal getMedian() {
            return median;
        }

        public void setMedian(BigDecimal median) {
            this.median = median;
        }

        public BigDecimal getPercentile5() {
            return percentile5;
        }

        public void setPercentile5(BigDecimal percentile5) {
            this.percentile5 = percentile5;
        }

        public BigDecimal getPercentile95() {
            return percentile95;
        }

        public void setPercentile95(BigDecimal percentile95) {
            this.percentile95 = percentile95;
        }

        public BigDecimal getMin() {
            return min;
        }

        public void setMin(BigDecimal min) {
            this.min = min;
        }

        public BigDecimal getMax() {
            return max;
        }

        public void setMax(BigDecimal max) {
            this.max = max;
        }
    }
}
