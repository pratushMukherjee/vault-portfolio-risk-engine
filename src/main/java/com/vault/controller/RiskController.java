package com.vault.controller;

import com.vault.dto.RiskReport;
import com.vault.exception.ResourceNotFoundException;
import com.vault.model.Portfolio;
import com.vault.repository.PortfolioRepository;
import com.vault.service.RiskCalculationService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/portfolios/{portfolioId}/risk")
public class RiskController {

    private final RiskCalculationService riskCalculationService;
    private final PortfolioRepository portfolioRepository;

    public RiskController(RiskCalculationService riskCalculationService,
                          PortfolioRepository portfolioRepository) {
        this.riskCalculationService = riskCalculationService;
        this.portfolioRepository = portfolioRepository;
    }

    @GetMapping
    public ResponseEntity<RiskReport> getRiskReport(
            @PathVariable Long portfolioId,
            Authentication authentication) {
        Portfolio portfolio = portfolioRepository.findById(portfolioId)
                .orElseThrow(() -> new ResourceNotFoundException("Portfolio", "id", portfolioId));

        if (!portfolio.getUser().getUsername().equals(authentication.getName())) {
            throw new IllegalArgumentException("Portfolio does not belong to the authenticated user");
        }

        RiskReport report = riskCalculationService.generateRiskReport(portfolioId);
        return ResponseEntity.ok(report);
    }
}
