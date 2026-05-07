cd ~/llm-lab
nano README.md
# 貼上 → Ctrl+O 存檔 → Enter → Ctrl+X 離開
或用 IntelliJ 直接打開 README.md 貼進去。
markdown# llm-lab

A hands-on lab building production-grade LLM client infrastructure in Java/Spring Boot.

This is a personal learning project to internalize LLM engineering fundamentals — from raw HTTP up to production patterns. Built as part of a structured 60-hour curriculum focused on what backend engineers actually need to ship LLM features in production.

## Goals

- Provider-agnostic LLM client abstraction (Anthropic + OpenAI, more to come)
- Production patterns: rate limiting, circuit breaker, cost tracking, observability
- Streaming, tool calling, structured output
- RAG pipeline on PostgreSQL + pgvector
- Model evaluation framework

## Tech Stack

- Java 21 (Virtual Threads where applicable)
- Spring Boot 3.5.x (Web + WebFlux for streaming)
- Maven
- PostgreSQL + pgvector (planned)
- OpenTelemetry + Prometheus + Grafana (planned)

## Status

| Phase | Topic | Status |
|-------|-------|--------|
| 1.1 | Raw curl experimentation, API comparison | Done |
| 1.2 | Spring Boot client v0.1 | Done |
| 1.3 | Provider abstraction (LlmClient interface) | Done |
| 1.4-5 | Streaming with WebFlux | In progress |
| 1.6-7 | Tool calling | Planned |
| 1.8 | Structured output | Planned |
| 1.9 | Cost calculator + model benchmarking | Planned |
| 1.10 | Prompt engineering discipline | Planned |
| 2 | RAG with pgvector | Planned |
| 3 | Production patterns (rate limit, circuit breaker, observability) | Planned |
| 4 | Agent patterns (ReAct loop, tool calling agent) | Planned |

## Setup

### Prerequisites

- Java 21
- Maven 3.8+
- Anthropic API key
- OpenAI API key

### Configure API keys

The application reads API keys from environment variables. Pick the option that matches your setup.

**Option A — IntelliJ IDEA Run Configuration (recommended for Windows users)**

1. Open `Run > Edit Configurations...`
2. Select the Spring Boot run configuration (or create one for `LlmLabApplication`)
3. Click `Modify options > Environment variables`
4. Add:
    - `ANTHROPIC_API_KEY=sk-ant-...`
    - `OPENAI_API_KEY=sk-...`
5. Apply and run

**Option B — Windows system environment variables**

1. Press `Win + R`, type `sysdm.cpl`, Enter
2. `Advanced` tab → `Environment Variables...`
3. Under `User variables`, click `New`:
    - Name: `ANTHROPIC_API_KEY`, Value: `sk-ant-...`
    - Name: `OPENAI_API_KEY`, Value: `sk-...`
4. Restart IntelliJ / terminal so the new variables are picked up

**Option C — WSL2 / Linux / macOS shell**

```bash
export ANTHROPIC_API_KEY="sk-ant-..."
export OPENAI_API_KEY="sk-..."
```

For persistence, add the lines to `~/.bashrc` or `~/.zshrc`.

### Run

**From IntelliJ:** click the green run button on `LlmLabApplication`.

**From the command line:**

```bash
mvn spring-boot:run
```

The server starts on `http://localhost:8080`.

### Try it

```bash
# Simple completion
curl "http://localhost:8080/chat/simple?provider=anthropic&msg=Hello"

# Multi-turn conversation with system prompt
curl -X POST http://localhost:8080/chat ^
  -H "Content-Type: application/json" ^
  -d "{\"provider\":\"anthropic\",\"system\":\"You are a Java mentor.\",\"messages\":[{\"role\":\"user\",\"content\":\"Explain Virtual Threads in one paragraph.\"}]}"

# Compare providers head-to-head
curl "http://localhost:8080/chat/compare?msg=Explain%20TCP%20vs%20UDP%20in%20one%20sentence"

# Streaming (SSE)
curl -N "http://localhost:8080/chat/stream?provider=anthropic&msg=Count%20from%201%20to%2010"
```

> Note: the `^` line continuation above is for Windows `cmd`. In PowerShell use a backtick `` ` ``. In bash use `\`.

## Project Structure

```
src/main/java/dev/drake/llmlab/
├── client/
│   ├── LlmClient.java              # Unified interface
│   ├── LlmRouter.java              # Provider routing
│   ├── ChatRequest.java            # Builder-based request
│   ├── ChatResponse.java           # Unified response with TokenUsage + StopReason
│   ├── ChatMessage.java            # Role + content
│   ├── TokenUsage.java
│   ├── StreamEvent.java            # Sealed interface for streaming events
│   ├── anthropic/
│   │   ├── AnthropicLlmClient.java # Provider impl
│   │   └── AnthropicDtos.java      # Wire-format DTOs
│   └── openai/
│       ├── OpenAiLlmClient.java
│       └── OpenAiDtos.java
├── config/
│   ├── LlmProperties.java
│   └── WebClientConfig.java
└── controller/
    └── ChatController.java
```

## Endpoints

| Method | Path | Description |
|--------|------|-------------|
| GET | `/chat/simple` | Quick single-message completion |
| POST | `/chat` | Multi-turn conversation with system prompt |
| GET | `/chat/compare` | Same prompt against all providers, side by side |
| GET | `/chat/stream` | Server-Sent Events streaming |

## License

MIT