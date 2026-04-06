package com.vault.service;

import com.vault.dto.TradeRequest;
import com.vault.dto.TradeResponse;
import com.vault.exception.ResourceNotFoundException;
import com.vault.model.*;
import com.vault.model.enums.TradeType;
import com.vault.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.MathContext;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class TradeService {

    private static final MathContext MC = MathContext.DECIMAL128;

    private final TradeRepository tradeRepository;
    private final PortfolioRepository portfolioRepository;
    private final AssetRepository assetRepository;
    private final PositionRepository positionRepository;

    public TradeService(TradeRepository tradeRepository,
                        PortfolioRepository portfolioRepository,
                        AssetRepository assetRepository,
                        PositionRepository positionRepository) {
        this.tradeRepository = tradeRepository;
        this.portfolioRepository = portfolioRepository;
        this.assetRepository = assetRepository;
        this.positionRepository = positionRepository;
    }

    @Transactional
    public TradeResponse executeTrade(Long portfolioId, String username, TradeRequest request) {
        Portfolio portfolio = portfolioRepository.findById(portfolioId)
                .orElseThrow(() -> new ResourceNotFoundException("Portfolio", "id", portfolioId));

        if (!portfolio.getUser().getUsername().equals(username)) {
            throw new IllegalArgumentException("Portfolio does not belong to the authenticated user");
        }

        Asset asset = assetRepository.findBySymbol(request.getSymbol())
                .orElseThrow(() -> new ResourceNotFoundException("Asset", "symbol", request.getSymbol()));

        TradeType tradeType = TradeType.valueOf(request.getTradeType().toUpperCase());

        if (tradeType == TradeType.SELL) {
            validateSell(portfolioId, asset.getId(), request.getQuantity());
        }

        Trade trade = new Trade(portfolio, asset, tradeType, request.getQuantity(), request.getPrice());
        trade = tradeRepository.save(trade);

        updatePosition(portfolio, asset, tradeType, request.getQuantity(), request.getPrice());

        return mapToResponse(trade);
    }

    @Transactional(readOnly = true)
    public List<TradeResponse> getPortfolioTrades(Long portfolioId, String username) {
        Portfolio portfolio = portfolioRepository.findById(portfolioId)
                .orElseThrow(() -> new ResourceNotFoundException("Portfolio", "id", portfolioId));

        if (!portfolio.getUser().getUsername().equals(username)) {
            throw new IllegalArgumentException("Portfolio does not belong to the authenticated user");
        }

        return tradeRepository.findByPortfolioIdOrderByExecutedAtDesc(portfolioId).stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    private void validateSell(Long portfolioId, Long assetId, BigDecimal quantity) {
        Optional<Position> positionOpt = positionRepository.findByPortfolioIdAndAssetId(portfolioId, assetId);
        if (positionOpt.isEmpty()) {
            throw new IllegalArgumentException("No position exists for this asset in the portfolio");
        }

        Position position = positionOpt.get();
        if (position.getQuantity().compareTo(quantity) < 0) {
            throw new IllegalArgumentException(
                    "Insufficient quantity. Available: " + position.getQuantity() + ", Requested: " + quantity);
        }
    }

    private void updatePosition(Portfolio portfolio, Asset asset, TradeType tradeType,
                                BigDecimal quantity, BigDecimal price) {
        Optional<Position> existingPosition = positionRepository.findByPortfolioIdAndAssetId(
                portfolio.getId(), asset.getId());

        if (tradeType == TradeType.BUY) {
            if (existingPosition.isPresent()) {
                Position position = existingPosition.get();
                BigDecimal totalCost = position.getAvgCost().multiply(position.getQuantity(), MC)
                        .add(price.multiply(quantity, MC));
                BigDecimal newQuantity = position.getQuantity().add(quantity);
                BigDecimal newAvgCost = totalCost.divide(newQuantity, MC);

                position.setQuantity(newQuantity);
                position.setAvgCost(newAvgCost);
                positionRepository.save(position);
            } else {
                Position position = new Position(portfolio, asset, quantity, price);
                positionRepository.save(position);
            }
        } else {
            Position position = existingPosition.get();
            BigDecimal newQuantity = position.getQuantity().subtract(quantity);

            if (newQuantity.compareTo(BigDecimal.ZERO) == 0) {
                positionRepository.delete(position);
            } else {
                position.setQuantity(newQuantity);
                positionRepository.save(position);
            }
        }
    }

    private TradeResponse mapToResponse(Trade trade) {
        TradeResponse response = new TradeResponse();
        response.setId(trade.getId());
        response.setSymbol(trade.getAsset().getSymbol());
        response.setAssetName(trade.getAsset().getName());
        response.setTradeType(trade.getTradeType().name());
        response.setQuantity(trade.getQuantity());
        response.setPrice(trade.getPrice());
        response.setTotalValue(trade.getQuantity().multiply(trade.getPrice(), MC));
        response.setExecutedAt(trade.getExecutedAt());
        return response;
    }
}
