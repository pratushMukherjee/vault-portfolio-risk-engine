package com.vault.controller;

import com.vault.dto.TradeRequest;
import com.vault.dto.TradeResponse;
import com.vault.service.TradeService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/portfolios/{portfolioId}/trades")
public class TradeController {

    private final TradeService tradeService;

    public TradeController(TradeService tradeService) {
        this.tradeService = tradeService;
    }

    @PostMapping
    public ResponseEntity<TradeResponse> executeTrade(
            @PathVariable Long portfolioId,
            @Valid @RequestBody TradeRequest request,
            Authentication authentication) {
        TradeResponse response = tradeService.executeTrade(portfolioId, authentication.getName(), request);
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @GetMapping
    public ResponseEntity<List<TradeResponse>> getPortfolioTrades(
            @PathVariable Long portfolioId,
            Authentication authentication) {
        List<TradeResponse> trades = tradeService.getPortfolioTrades(portfolioId, authentication.getName());
        return ResponseEntity.ok(trades);
    }
}
