package dev.drake.llmlab.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "llm")
public record LlmProperties(
        Provider anthropic,
        Provider openai
) {
    public record Provider(
            String apiKey,
            String baseUrl,
            String version
    ) {}
}