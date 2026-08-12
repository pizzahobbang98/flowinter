package com.flowinter.integration.hermes.dto;

import java.util.List;

public record HermesChatCompletionRequest(List<HermesChatMessage> messages) {
}
