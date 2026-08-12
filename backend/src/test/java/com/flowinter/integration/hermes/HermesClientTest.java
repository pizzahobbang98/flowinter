package com.flowinter.integration.hermes;

import com.flowinter.integration.hermes.config.HermesProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.net.URI;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class HermesClientTest {

    private MockRestServiceServer server;
    private HermesClient hermesClient;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        hermesClient = new HermesClient(
                builder,
                new HermesProperties(URI.create("http://hermes.test"), "test-api-key")
        );
    }

    @Test
    void returnsFirstAssistantMessageContent() {
        server.expect(requestTo("http://hermes.test/v1/chat/completions"))
                .andExpect(method(org.springframework.http.HttpMethod.POST))
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(header("Authorization", "Bearer test-api-key"))
                .andExpect(jsonPath("$.messages[0].role").value("user"))
                .andExpect(jsonPath("$.messages[0].content").value("Check the operational status."))
                .andRespond(withSuccess(
                        "{\"choices\":[{\"message\":{\"role\":\"assistant\",\"content\":\"Review the pending work item.\"}}]}",
                        MediaType.APPLICATION_JSON
                ));

        String response = hermesClient.chat("Check the operational status.");

        assertThat(response).isEqualTo("Review the pending work item.");
        server.verify();
    }

    @Test
    void convertsServerErrorsToHermesClientException() {
        server.expect(requestTo("http://hermes.test/v1/chat/completions"))
                .andRespond(withServerError());

        assertThatThrownBy(() -> hermesClient.chat("Check the operational status."))
                .isInstanceOf(HermesClientException.class)
                .hasMessage("Hermes Gateway returned HTTP 500");
    }

    @Test
    void rejectsResponsesWithoutChoices() {
        server.expect(requestTo("http://hermes.test/v1/chat/completions"))
                .andRespond(withSuccess("{}", MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> hermesClient.chat("Check the operational status."))
                .isInstanceOf(HermesClientException.class)
                .hasMessage("Hermes Gateway response did not contain choices");
    }
}
