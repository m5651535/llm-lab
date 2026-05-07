package dev.drake.llmlab.client;

import java.util.List;

public record ChatRequest(
        List<ChatMessage> messages,
        String model,
        Integer maxTokens,
        Double temperature
) {
    // Builder pattern 讓使用更方便
    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private List<ChatMessage> messages;
        private String model;
        private Integer maxTokens = 1024;
        private Double temperature;

        public Builder messages(List<ChatMessage> messages) {
            this.messages = messages;
            return this;
        }

        public Builder model(String model) {
            this.model = model;
            return this;
        }

        public Builder maxTokens(Integer maxTokens) {
            this.maxTokens = maxTokens;
            return this;
        }

        public Builder temperature(Double temperature) {
            this.temperature = temperature;
            return this;
        }

        public ChatRequest build() {
            return new ChatRequest(messages, model, maxTokens, temperature);
        }
    }
}