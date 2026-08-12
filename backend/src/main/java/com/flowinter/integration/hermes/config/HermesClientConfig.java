package com.flowinter.integration.hermes.config;

import com.flowinter.integration.hermes.HermesClient;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(HermesProperties.class)
public class HermesClientConfig {

    @Bean
    HermesClient hermesClient(RestClient.Builder restClientBuilder, HermesProperties properties) {
        return new HermesClient(restClientBuilder, properties);
    }
}
