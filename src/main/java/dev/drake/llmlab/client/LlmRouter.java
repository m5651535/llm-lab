package dev.drake.llmlab.client;

import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class LlmRouter {

    private final Map<String, LlmClient> clients;

    public LlmRouter(List<LlmClient> implementations) {
        this.clients = implementations.stream()
                .collect(Collectors.toMap(LlmClient::providerName, c -> c));
    }

    public LlmClient get(String providerName) {
        var client = clients.get(providerName);
        if (client == null) {
            throw new IllegalArgumentException(
                    "Unknown provider: " + providerName +
                            ". Available: " + clients.keySet());
        }
        return client;
    }

    public Map<String, LlmClient> all() {
        return Map.copyOf(clients);
    }
}