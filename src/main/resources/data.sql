-- Seed data for Vault Portfolio Risk Engine
-- BCrypt-encoded passwords (plaintext: "password")

-- Users
INSERT INTO users (username, password, role, created_at) VALUES
('admin', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'ADMIN', CURRENT_TIMESTAMP),
('trader', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'TRADER', CURRENT_TIMESTAMP);

-- Assets
INSERT INTO assets (symbol, name, asset_type, current_price, last_updated) VALUES
('AAPL', 'Apple Inc.', 'EQUITY', 178.5000, CURRENT_TIMESTAMP),
('GOOGL', 'Alphabet Inc.', 'EQUITY', 141.8000, CURRENT_TIMESTAMP),
('MSFT', 'Microsoft Corp.', 'EQUITY', 378.9000, CURRENT_TIMESTAMP),
('AMZN', 'Amazon.com Inc.', 'EQUITY', 178.2500, CURRENT_TIMESTAMP),
('US-BOND-10Y', 'US Treasury 10-Year Bond', 'BOND', 95.7500, CURRENT_TIMESTAMP);

-- Portfolios
INSERT INTO portfolios (name, user_id, created_at, updated_at) VALUES
('Growth Portfolio', 1, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('Conservative Portfolio', 2, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

-- Positions (portfolio 1: Growth Portfolio - admin)
INSERT INTO positions (portfolio_id, asset_id, quantity, avg_cost, purchased_at) VALUES
(1, 1, 100.0000, 150.0000, CURRENT_TIMESTAMP),
(1, 2, 50.0000, 130.0000, CURRENT_TIMESTAMP),
(1, 3, 75.0000, 350.0000, CURRENT_TIMESTAMP);

-- Positions (portfolio 2: Conservative Portfolio - trader)
INSERT INTO positions (portfolio_id, asset_id, quantity, avg_cost, purchased_at) VALUES
(2, 4, 200.0000, 165.0000, CURRENT_TIMESTAMP),
(2, 5, 500.0000, 98.0000, CURRENT_TIMESTAMP),
(2, 1, 30.0000, 160.0000, CURRENT_TIMESTAMP);

-- Trades (portfolio 1)
INSERT INTO trades (portfolio_id, asset_id, trade_type, quantity, price, executed_at) VALUES
(1, 1, 'BUY', 100.0000, 150.0000, CURRENT_TIMESTAMP),
(1, 2, 'BUY', 50.0000, 130.0000, CURRENT_TIMESTAMP),
(1, 3, 'BUY', 75.0000, 350.0000, CURRENT_TIMESTAMP),
(1, 1, 'BUY', 20.0000, 155.0000, CURRENT_TIMESTAMP);

-- Trades (portfolio 2)
INSERT INTO trades (portfolio_id, asset_id, trade_type, quantity, price, executed_at) VALUES
(2, 4, 'BUY', 200.0000, 165.0000, CURRENT_TIMESTAMP),
(2, 5, 'BUY', 500.0000, 98.0000, CURRENT_TIMESTAMP),
(2, 1, 'BUY', 50.0000, 160.0000, CURRENT_TIMESTAMP),
(2, 1, 'SELL', 20.0000, 175.0000, CURRENT_TIMESTAMP);
