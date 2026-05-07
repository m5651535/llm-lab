package dev.drake.llmlab.client.openai;

import dev.drake.llmlab.client.*;
import dev.drake.llmlab.config.LlmProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
public class OpenAiLlmClient implements LlmClient {

    private static final Logger log = LoggerFactory.getLogger(OpenAiLlmClient.class);
    private static final String DEFAULT_MODEL = "gpt-4o-mini";

    private final RestClient client;

    public OpenAiLlmClient(LlmProperties properties) {
        var config = properties.openai();
        this.client = RestClient.builder()
                .baseUrl(config.baseUrl())
                .defaultHeader("Authorization", "Bearer " + config.apiKey())
                .build();
    }

    @Override
    public ChatResponse complete(ChatRequest request) {
        var openAiRequest = toOpenAiRequest(request);

        log.debug("[OpenAI] sending request: model={}, messages={}",
                openAiRequest.model(), openAiRequest.messages().size());

        var openAiResponse = client.post()
                .uri("/chat/completions")
                .contentType(MediaType.APPLICATION_JSON)
                .body(openAiRequest)
                .retrieve()
                .body(OpenAiDtos.Response.class);

        var choice = openAiResponse.choices().get(0);
        log.debug("[OpenAI] response: id={}, finish_reason={}, tokens={}+{}",
                openAiResponse.id(),
                choice.finishReason(),
                openAiResponse.usage().promptTokens(),
                openAiResponse.usage().completionTokens());

        return toChatResponse(openAiResponse);
    }

    @Override
    public String providerName() {
        return "openai";
    }

    @Override
    public String defaultModel() {
        return DEFAULT_MODEL;
    }

    private OpenAiDtos.Request toOpenAiRequest(ChatRequest request) {
        // OpenAI 的 system 跟 user/assistant 平級，全部丟進 messages
        var messages = request.messages().stream()
                .map(msg -> new OpenAiDtos.Message(
                        switch (msg.role()) {
                            case SYSTEM -> "system";
                            case USER -> "user";
                            case ASSISTANT -> "assistant";
                        },
                        msg.content()
                ))
                .toList();

        return new OpenAiDtos.Request(
                request.model() != null ? request.model() : DEFAULT_MODEL,
                messages,
                request.maxTokens(),
                request.temperature()
        );
    }

    private ChatResponse toChatResponse(OpenAiDtos.Response response) {
        var choice = response.choices().get(0);

        return new ChatResponse(
                choice.message().content(),
                mapFinishReason(choice.finishReason()),
                new TokenUsage(
                        response.usage().promptTokens(),
                        response.usage().completionTokens()
                ),
                response.model(),
                providerName()
        );
    }

    private ChatResponse.StopReason mapFinishReason(String openAiFinishReason) {
        return switch (openAiFinishReason) {
            case "stop" -> ChatResponse.StopReason.STOP_NATURAL;
            case "length" -> ChatResponse.StopReason.MAX_TOKENS;
            case "tool_calls" -> ChatResponse.StopReason.TOOL_CALL;
            case "content_filter" -> ChatResponse.StopReason.CONTENT_FILTER;
            default -> ChatResponse.StopReason.OTHER;
        };
    }
}