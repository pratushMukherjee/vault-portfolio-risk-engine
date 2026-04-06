package com.vault.service;

import com.vault.dto.PortfolioRequest;
import com.vault.dto.PortfolioResponse;
import com.vault.exception.ResourceNotFoundException;
import com.vault.model.Portfolio;
import com.vault.model.Position;
import com.vault.model.User;
import com.vault.repository.PortfolioRepository;
import com.vault.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class PortfolioService {

    private final PortfolioRepository portfolioRepository;
    private final UserRepository userRepository;

    public PortfolioService(PortfolioRepository portfolioRepository, UserRepository userRepository) {
        this.portfolioRepository = portfolioRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public PortfolioResponse createPortfolio(String username, PortfolioRequest request) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User", "username", username));

        Portfolio portfolio = new Portfolio(request.getName(), user);
        portfolio = portfolioRepository.save(portfolio);
        return mapToResponse(portfolio);
    }

    @Transactional(readOnly = true)
    public List<PortfolioResponse> getUserPortfolios(String username) {
        return portfolioRepository.findByUserUsername(username).stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public PortfolioResponse getPortfolio(Long id, String username) {
        Portfolio portfolio = portfolioRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Portfolio", "id", id));

        if (!portfolio.getUser().getUsername().equals(username)) {
            throw new IllegalArgumentException("Portfolio does not belong to the authenticated user");
        }

        return mapToResponse(portfolio);
    }

    @Transactional
    public PortfolioResponse updatePortfolio(Long id, String username, PortfolioRequest request) {
        Portfolio portfolio = portfolioRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Portfolio", "id", id));

        if (!portfolio.getUser().getUsername().equals(username)) {
            throw new IllegalArgumentException("Portfolio does not belong to the authenticated user");
        }

        portfolio.setName(request.getName());
        portfolio = portfolioRepository.save(portfolio);
        return mapToResponse(portfolio);
    }

    @Transactional
    public void deletePortfolio(Long id, String username) {
        Portfolio portfolio = portfolioRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Portfolio", "id", id));

        if (!portfolio.getUser().getUsername().equals(username)) {
            throw new IllegalArgumentException("Portfolio does not belong to the authenticated user");
        }

        portfolioRepository.delete(portfolio);
    }

    private PortfolioResponse mapToResponse(Portfolio portfolio) {
        PortfolioResponse response = new PortfolioResponse();
        response.setId(portfolio.getId());
        response.setName(portfolio.getName());
        response.setOwner(portfolio.getUser().getUsername());
        response.setCreatedAt(portfolio.getCreatedAt());
        response.setUpdatedAt(portfolio.getUpdatedAt());

        List<PortfolioResponse.PositionDetail> positionDetails = portfolio.getPositions().stream()
                .map(this::mapPositionToDetail)
                .collect(Collectors.toList());
        response.setPositions(positionDetails);

        BigDecimal totalValue = positionDetails.stream()
                .map(PortfolioResponse.PositionDetail::getMarketValue)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        response.setTotalValue(totalValue);

        return response;
    }

    private PortfolioResponse.PositionDetail mapPositionToDetail(Position position) {
        PortfolioResponse.PositionDetail detail = new PortfolioResponse.PositionDetail();
        detail.setSymbol(position.getAsset().getSymbol());
        detail.setAssetName(position.getAsset().getName());
        detail.setQuantity(position.getQuantity());
        detail.setAvgCost(position.getAvgCost());
        detail.setCurrentPrice(position.getAsset().getCurrentPrice());

        BigDecimal marketValue = position.getQuantity().multiply(position.getAsset().getCurrentPrice());
        detail.setMarketValue(marketValue);

        BigDecimal costBasis = position.getQuantity().multiply(position.getAvgCost());
        detail.setUnrealizedPnl(marketValue.subtract(costBasis));

        return detail;
    }
}
