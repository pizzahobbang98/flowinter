package com.flowinter.integration.hermes;

import com.flowinter.integration.hermes.config.HermesProperties;
import com.flowinter.integration.hermes.dto.HermesChatCompletionRequest;
import com.flowinter.integration.hermes.dto.HermesChatCompletionResponse;
import com.flowinter.integration.hermes.dto.HermesChatMessage;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.List;

public class HermesClient {

    private final RestClient restClient;
    private final String apiKey;

    public HermesClient(RestClient.Builder restClientBuilder, HermesProperties properties) {
        this.restClient = restClientBuilder
                .baseUrl(properties.baseUrl().toString())
                .build();
        this.apiKey = properties.apiKey();
    }

    public String chat(String message) {
        if (!StringUtils.hasText(message)) {
            throw new IllegalArgumentException("message must not be blank");
        }

        HermesChatCompletionRequest request = new HermesChatCompletionRequest(
                List.of(new HermesChatMessage("user", message))
        );

        try {
            HermesChatCompletionResponse response = restClient.post()
                    .uri("/v1/chat/completions")
                    .contentType(MediaType.APPLICATION_JSON)
                    .headers(headers -> {
                        if (StringUtils.hasText(apiKey)) {
                            headers.setBearerAuth(apiKey);
                        }
                    })
                    .body(request)
                    .retrieve()
                    .onStatus(HttpStatusCode::isError, (clientRequest, clientResponse) -> {
                        throw new HermesClientException(
                                "Hermes Gateway returned HTTP " + clientResponse.getStatusCode().value()
                        );
                    })
                    .body(HermesChatCompletionResponse.class);

            return extractAssistantContent(response);
        } catch (HermesClientException exception) {
            throw exception;
        } catch (RestClientException exception) {
            throw new HermesClientException("Could not call Hermes Gateway", exception);
        }
    }

    private String extractAssistantContent(HermesChatCompletionResponse response) {
        if (response == null || response.choices() == null || response.choices().isEmpty()) {
            throw new HermesClientException("Hermes Gateway response did not contain choices");
        }

        HermesChatCompletionResponse.Choice firstChoice = response.choices().getFirst();
        if (firstChoice == null || firstChoice.message() == null
                || !StringUtils.hasText(firstChoice.message().content())) {
            throw new HermesClientException("Hermes Gateway response did not contain assistant content");
        }

        return firstChoice.message().content();
    }
}
