package com.vault;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
class VaultApplicationTests {

    @Test
    void contextLoads() {
        // Verifies the entire Spring application context starts successfully,
        // including all beans, configurations, and auto-wiring.
    }
}
