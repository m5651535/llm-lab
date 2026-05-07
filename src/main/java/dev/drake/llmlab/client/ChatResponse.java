package dev.drake.llmlab.client;

public record ChatResponse(
        String content,
        StopReason stopReason,
        TokenUsage usage,
        String model,
        String provider
) {
    public enum StopReason {
        STOP_NATURAL,    // 自然結束
        MAX_TOKENS,      // 撞到上限被截斷
        TOOL_CALL,       // model 決定呼叫 tool
        CONTENT_FILTER,  // 被安全機制擋
        OTHER
    }
}