package dev.drake.llmlab.controller;

import dev.drake.llmlab.client.*;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/chat")
public class ChatController {

    private final LlmRouter router;

    public ChatController(LlmRouter router) {
        this.router = router;
    }

    /**
     * 簡單版：單句 user message
     * GET /chat/simple?provider=anthropic&msg=Hello
     */
    @GetMapping("/simple")
    public Map<String, Object> simpleChat(
            @RequestParam String provider,
            @RequestParam String msg
    ) {
        var response = router.get(provider).complete(msg);
        return Map.of(
                "content", response.content(),
                "model", response.model(),
                "stopReason", response.stopReason(),
                "tokens", Map.of(
                        "input", response.usage().inputTokens(),
                        "output", response.usage().outputTokens(),
                        "total", response.usage().total()
                )
        );
    }

    /**
     * 完整版：多輪對話 + system prompt
     * POST /chat
     * Body: { "provider": "anthropic", "system": "...", "messages": [...] }
     */
    @PostMapping
    public Map<String, Object> chat(@RequestBody ChatRequestDto dto) {
        var messages = new java.util.ArrayList<ChatMessage>();
        if (dto.system() != null && !dto.system().isBlank()) {
            messages.add(ChatMessage.system(dto.system()));
        }
        for (var m : dto.messages()) {
            messages.add(new ChatMessage(ChatMessage.Role.valueOf(m.role().toUpperCase()), m.content()));
        }

        var request = ChatRequest.builder()
                .messages(messages)
                .model(dto.model())
                .maxTokens(dto.maxTokens())
                .temperature(dto.temperature())
                .build();

        var response = router.get(dto.provider()).complete(request);

        return Map.of(
                "content", response.content(),
                "model", response.model(),
                "stopReason", response.stopReason(),
                "tokens", Map.of(
                        "input", response.usage().inputTokens(),
                        "output", response.usage().outputTokens(),
                        "total", response.usage().total()
                )
        );
    }

    /**
     * 同題對打：同樣的問題打給所有 provider 比較
     * GET /chat/compare?msg=Hello
     */
    @GetMapping("/compare")
    public Map<String, Object> compare(@RequestParam String msg) {
        var results = new java.util.LinkedHashMap<String, Object>();
        for (var entry : router.all().entrySet()) {
            try {
                long start = System.currentTimeMillis();
                var response = entry.getValue().complete(msg);
                long latency = System.currentTimeMillis() - start;

                results.put(entry.getKey(), Map.of(
                        "content", response.content(),
                        "model", response.model(),
                        "tokens", response.usage().total(),
                        "latencyMs", latency
                ));
            } catch (Exception e) {
                results.put(entry.getKey(), Map.of("error", e.getMessage()));
            }
        }
        return results;
    }

    // ----- DTOs -----

    public record ChatRequestDto(
            String provider,
            String model,
            String system,
            List<MessageDto> messages,
            Integer maxTokens,
            Double temperature
    ) {}

    public record MessageDto(String role, String content) {}
}