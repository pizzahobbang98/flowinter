package com.flowinter.integration.hermes.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.net.URI;

@ConfigurationProperties(prefix = "hermes")
public record HermesProperties(URI baseUrl, String apiKey) {
}
