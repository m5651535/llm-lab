package dev.drake.llmlab.client;

public record TokenUsage(int inputTokens, int outputTokens) {
    public int total() {
        return inputTokens + outputTokens;
    }
}