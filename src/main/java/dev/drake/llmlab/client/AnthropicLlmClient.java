package dev.drake.llmlab.client.anthropic;

import dev.drake.llmlab.client.*;
import dev.drake.llmlab.config.LlmProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.List;

@Service
public class AnthropicLlmClient implements LlmClient {

    private static final Logger log = LoggerFactory.getLogger(AnthropicLlmClient.class);
    private static final String DEFAULT_MODEL = "claude-sonnet-4-5";

    private final RestClient client;

    public AnthropicLlmClient(LlmProperties properties) {
        var config = properties.anthropic();
        this.client = RestClient.builder()
                .baseUrl(config.baseUrl())
                .defaultHeader("x-api-key", config.apiKey())
                .defaultHeader("anthropic-version", config.version())
                .build();
    }

    @Override
    public ChatResponse complete(ChatRequest request) {
        var anthropicRequest = toAnthropicRequest(request);

        log.debug("[Anthropic] sending request: model={}, messages={}",
                anthropicRequest.model(), anthropicRequest.messages().size());

        var anthropicResponse = client.post()
                .uri("/messages")
                .contentType(MediaType.APPLICATION_JSON)
                .body(anthropicRequest)
                .retrieve()
                .body(AnthropicDtos.Response.class);

        log.debug("[Anthropic] response: id={}, stop_reason={}, tokens={}+{}",
                anthropicResponse.id(),
                anthropicResponse.stopReason(),
                anthropicResponse.usage().inputTokens(),
                anthropicResponse.usage().outputTokens());

        return toChatResponse(anthropicResponse);
    }

    @Override
    public String providerName() {
        return "anthropic";
    }

    @Override
    public String defaultModel() {
        return DEFAULT_MODEL;
    }

    // ----- 轉換 -----

    private AnthropicDtos.Request toAnthropicRequest(ChatRequest request) {
        // Anthropic 的特殊處理：system 拉到頂層、messages 只能 user/assistant
        String systemPrompt = null;
        var messages = new java.util.ArrayList<AnthropicDtos.Message>();

        for (var msg : request.messages()) {
            switch (msg.role()) {
                case SYSTEM -> systemPrompt = msg.content();
                case USER -> messages.add(new AnthropicDtos.Message("user", msg.content()));
                case ASSISTANT -> messages.add(new AnthropicDtos.Message("assistant", msg.content()));
            }
        }

        return new AnthropicDtos.Request(
                request.model() != null ? request.model() : DEFAULT_MODEL,
                request.maxTokens() != null ? request.maxTokens() : 1024,
                systemPrompt,
                messages,
                request.temperature()
        );
    }

    private ChatResponse toChatResponse(AnthropicDtos.Response response) {
        // Anthropic 的 content 是 array of typed blocks，抽出 text type 的內容
        String text = response.content().stream()
                .filter(block -> "text".equals(block.type()))
                .map(AnthropicDtos.ContentBlock::text)
                .findFirst()
                .orElse("");

        return new ChatResponse(
                text,
                mapStopReason(response.stopReason()),
                new TokenUsage(response.usage().inputTokens(), response.usage().outputTokens()),
                response.model(),
                providerName()
        );
    }

    private ChatResponse.StopReason mapStopReason(String anthropicStopReason) {
        return switch (anthropicStopReason) {
            case "end_turn" -> ChatResponse.StopReason.STOP_NATURAL;
            case "max_tokens" -> ChatResponse.StopReason.MAX_TOKENS;
            case "tool_use" -> ChatResponse.StopReason.TOOL_CALL;
            case "refusal" -> ChatResponse.StopReason.CONTENT_FILTER;
            default -> ChatResponse.StopReason.OTHER;
        };
    }
}