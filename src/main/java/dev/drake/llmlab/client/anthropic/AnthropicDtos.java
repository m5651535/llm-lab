package dev.drake.llmlab.client.anthropic;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

public class AnthropicDtos {

    // ----- Request -----

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Request(
            String model,
            @JsonProperty("max_tokens") int maxTokens,
            String system,
            List<Message> messages,
            Double temperature
    ) {}

    public record Message(String role, String content) {}

    // ----- Response -----

    public record Response(
            String id,
            String model,
            String role,
            List<ContentBlock> content,
            @JsonProperty("stop_reason") String stopReason,
            Usage usage
    ) {}

    public record ContentBlock(String type, String text) {}

    public record Usage(
            @JsonProperty("input_tokens") int inputTokens,
            @JsonProperty("output_tokens") int outputTokens
    ) {}
}