package com.flowinter.integration.hermes.dto;

import java.util.List;

public record HermesChatCompletionResponse(List<Choice> choices) {

    public record Choice(HermesChatMessage message) {
    }
}
