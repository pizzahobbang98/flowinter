package com.flowinter.integration.hermes;

import com.flowinter.integration.hermes.config.HermesProperties;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.web.client.RestClient;

import java.net.URI;

import static org.assertj.core.api.Assertions.assertThat;

@EnabledIfEnvironmentVariable(named = "RUN_HERMES_SMOKE_TEST", matches = "(?i)true")
class HermesGatewaySmokeTest {

    @Test
    void callsRunningHermesGateway() {
        String baseUrl = System.getenv().getOrDefault("HERMES_BASE_URL", "http://localhost:8642");
        String apiKey = System.getenv("HERMES_API_KEY");
        HermesClient hermesClient = new HermesClient(
                RestClient.builder(),
                new HermesProperties(URI.create(baseUrl), apiKey)
        );

        String response = hermesClient.chat("Reply with exactly: FLOWINTER_HERMES_OK");

        assertThat(response).isNotBlank();
        assertThat(response).contains("FLOWINTER_HERMES_OK");
    }
}
