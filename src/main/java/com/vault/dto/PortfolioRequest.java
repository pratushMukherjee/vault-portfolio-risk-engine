package com.vault.dto;

import jakarta.validation.constraints.NotBlank;

public class PortfolioRequest {

    @NotBlank(message = "Portfolio name is required")
    private String name;

    public PortfolioRequest() {
    }

    public PortfolioRequest(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }
}
