package com.flowinter.demo;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "flowinter.calendar")
public record DemoCalendarProperties(
        String backendLeadId,
        String backendSeniorId,
        String aiLeadId,
        String mlEngineerId
) {
}
