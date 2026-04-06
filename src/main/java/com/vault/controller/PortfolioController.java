package com.vault.controller;

import com.vault.dto.PortfolioRequest;
import com.vault.dto.PortfolioResponse;
import com.vault.service.PortfolioService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/portfolios")
public class PortfolioController {

    private final PortfolioService portfolioService;

    public PortfolioController(PortfolioService portfolioService) {
        this.portfolioService = portfolioService;
    }

    @PostMapping
    public ResponseEntity<PortfolioResponse> createPortfolio(
            @Valid @RequestBody PortfolioRequest request,
            Authentication authentication) {
        PortfolioResponse response = portfolioService.createPortfolio(authentication.getName(), request);
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @GetMapping
    public ResponseEntity<List<PortfolioResponse>> getUserPortfolios(Authentication authentication) {
        List<PortfolioResponse> portfolios = portfolioService.getUserPortfolios(authentication.getName());
        return ResponseEntity.ok(portfolios);
    }

    @GetMapping("/{id}")
    public ResponseEntity<PortfolioResponse> getPortfolio(
            @PathVariable Long id,
            Authentication authentication) {
        PortfolioResponse response = portfolioService.getPortfolio(id, authentication.getName());
        return ResponseEntity.ok(response);
    }

    @PutMapping("/{id}")
    public ResponseEntity<PortfolioResponse> updatePortfolio(
            @PathVariable Long id,
            @Valid @RequestBody PortfolioRequest request,
            Authentication authentication) {
        PortfolioResponse response = portfolioService.updatePortfolio(id, authentication.getName(), request);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deletePortfolio(
            @PathVariable Long id,
            Authentication authentication) {
        portfolioService.deletePortfolio(id, authentication.getName());
        return ResponseEntity.noContent().build();
    }
}
