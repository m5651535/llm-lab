package dev.drake.llmlab.client;

public interface LlmClient {

    /**
     * 完整 API：給 ChatRequest 拿 ChatResponse
     */
    ChatResponse complete(ChatRequest request);

    /**
     * 快速 API：單句 user message + 預設 model
     */
    default ChatResponse complete(String userMessage) {
        return complete(ChatRequest.builder()
                .messages(java.util.List.of(ChatMessage.user(userMessage)))
                .model(defaultModel())
                .build());
    }

    /**
     * provider 名稱（"anthropic" / "openai"），用於識別跟 routing
     */
    String providerName();

    /**
     * 該 provider 的預設 model
     */
    String defaultModel();
}