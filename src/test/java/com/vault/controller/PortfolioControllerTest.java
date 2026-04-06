package com.vault.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vault.dto.PortfolioRequest;
import com.vault.dto.RegisterRequest;
import com.vault.model.Asset;
import com.vault.model.Portfolio;
import com.vault.model.Position;
import com.vault.model.User;
import com.vault.model.enums.AssetType;
import com.vault.repository.AssetRepository;
import com.vault.repository.PortfolioRepository;
import com.vault.repository.PositionRepository;
import com.vault.repository.UserRepository;
import com.vault.security.JwtTokenProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PortfolioControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PortfolioRepository portfolioRepository;

    @Autowired
    private AssetRepository assetRepository;

    @Autowired
    private PositionRepository positionRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private String traderToken;
    private User traderUser;

    @BeforeEach
    void setUp() {
        positionRepository.deleteAll();
        portfolioRepository.deleteAll();
        assetRepository.deleteAll();
        userRepository.deleteAll();

        traderUser = new User("testtrader", passwordEncoder.encode("password"), "TRADER");
        userRepository.save(traderUser);
        traderToken = jwtTokenProvider.generateToken("testtrader", "TRADER");
    }

    @Test
    void createPortfolio_WithValidToken_ReturnsCreatedPortfolio() throws Exception {
        PortfolioRequest request = new PortfolioRequest("Tech Growth Fund");

        mockMvc.perform(post("/api/portfolios")
                        .header("Authorization", "Bearer " + traderToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Tech Growth Fund"))
                .andExpect(jsonPath("$.owner").value("testtrader"))
                .andExpect(jsonPath("$.id").isNumber());
    }

    @Test
    void getPortfolios_WithoutToken_ReturnsUnauthorized() throws Exception {
        mockMvc.perform(get("/api/portfolios")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void getPortfolio_WithPositions_ReturnsTotalValue() throws Exception {
        // Create portfolio
        Portfolio portfolio = new Portfolio("Value Fund", traderUser);
        portfolio = portfolioRepository.save(portfolio);

        // Create asset
        Asset aapl = new Asset("AAPL", "Apple Inc.", AssetType.EQUITY, new BigDecimal("175.0000"));
        aapl = assetRepository.save(aapl);

        // Create position
        Position position = new Position(portfolio, aapl, new BigDecimal("100.0000"), new BigDecimal("150.0000"));
        positionRepository.save(position);

        mockMvc.perform(get("/api/portfolios/" + portfolio.getId())
                        .header("Authorization", "Bearer " + traderToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Value Fund"))
                .andExpect(jsonPath("$.positions").isArray())
                .andExpect(jsonPath("$.positions[0].symbol").value("AAPL"))
                .andExpect(jsonPath("$.positions[0].quantity").value(100.0000))
                .andExpect(jsonPath("$.totalValue").isNumber());
    }
}
