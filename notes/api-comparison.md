# LLM API 對比筆記 — OpenAI vs Anthropic

> 第 1 小時產出，2026/05/06
> 純 curl 實測後的第一手對比，後面寫 Java abstraction 的依據

---

## 基本資訊

| 比較項 | OpenAI | Anthropic |
|--------|--------|-----------|
| Endpoint | `POST https://api.openai.com/v1/chat/completions` | `POST https://api.anthropic.com/v1/messages` |
| 認證 header | `Authorization: Bearer $KEY` | `x-api-key: $KEY` |
| 額外必要 header | 無 | `anthropic-version: 2023-06-01` |
| Content-Type | `application/json` | `application/json` |

---

## Request 結構

| 比較項 | OpenAI | Anthropic |
|--------|--------|-----------|
| `model` | 必填，如 `gpt-4o-mini` | 必填，如 `claude-sonnet-4-5` |
| `max_tokens` | 選填（不填用 model 預設上限） | **必填** |
| `messages` 陣列 | 支援 `system` / `user` / `assistant` 三種 role | 只支援 `user` / `assistant`，system 是頂層獨立欄位 |
| System prompt 放哪 | `messages` 陣列第一個 `{role: "system", content: "..."}` | 頂層 `system: "..."` 欄位（推薦）或在 messages 內 |
| `temperature` | 0~2 | 0~1 |
| 一個 request 多個回答 | 支援（`n` 參數） | 不支援 |

---

## Response 結構

| 比較項 | OpenAI | Anthropic |
|--------|--------|-----------|
| 唯一 ID | `id: "chatcmpl-..."` | `id: "msg_..."` |
| Model 實際版本 | `model: "gpt-4o-mini-2024-07-18"`（snapshot） | `model: "claude-sonnet-4-5-20250929"`（snapshot） |
| 回應內容路徑 | `choices[0].message.content` | `content[0].text` |
| Content 結構 | 單一 string | array of typed blocks（type 可為 text / tool_use / thinking） |
| Stop reason 欄位 | `finish_reason` | `stop_reason` |
| 「正常結束」值 | `"stop"` | `"end_turn"` |
| 「撞到 max tokens」值 | `"length"` | `"max_tokens"` |
| 「呼叫 tool」值 | `"tool_calls"` | `"tool_use"` |
| 「被安全機制擋」 | `"content_filter"` | `refusal` 欄位獨立呈現 |

---

## Token 與計費欄位

| 比較項 | OpenAI | Anthropic |
|--------|--------|-----------|
| Input token 欄位 | `usage.prompt_tokens` | `usage.input_tokens` |
| Output token 欄位 | `usage.completion_tokens` | `usage.output_tokens` |
| 總和 | `usage.total_tokens` | 無（自己加） |
| Prompt cache hit | `usage.prompt_tokens_details.cached_tokens` | `usage.cache_read_input_tokens` |
| Prompt cache 寫入 | 自動，無獨立欄位 | `usage.cache_creation_input_tokens` |
| Cache TTL | 自動 5–10 分鐘 | 可選 5 分鐘 / 1 小時（`ephemeral_5m` / `ephemeral_1h`） |
| Reasoning tokens | `completion_tokens_details.reasoning_tokens`（o-series / GPT-5 才有） | 無對應（thinking 算在 output 內） |

---

## 實測成本紀錄（同一個 prompt：Hello + 一句自介）

| Model | Input tokens | Output tokens | 該次成本 |
|-------|--------------|---------------|----------|
| gpt-4o-mini | 19 | 27 | ~$0.0000191 |
| claude-sonnet-4-5 | 19 | 31 | ~$0.000522 |

**結論**：相同任務 Sonnet 4.5 比 mini 貴 ~27 倍。但小任務看不出品質差距 — 印證了「選 model 是工程決策不是『用最強的』」。

---

## 重要觀念（從這次實測得出）

### 1. Model alias vs snapshot
- 你 request 寫 `gpt-4o-mini`，response 回 `gpt-4o-mini-2024-07-18`
- alias 自動指向當前最新 snapshot — **行為可能悄悄漂移**
- **eval 跟 production 一定用 snapshot ID**，個人 prototype 用 alias

### 2. LLM 是 stateless
- 沒有「記憶」，每次 request 獨立
- 「對話」是 client 端把整段歷史每次都送回去
- 長對話 input tokens 是 **O(n²)** 增長 → 成本 / context window 都是工程挑戰
- 業界解法：sliding window / summarization / RAG-based memory / prompt caching（後面階段會學）

### 3. Stop reason 一定要檢查
- `length` / `max_tokens` 表示回答被截斷不完整
- production 不檢查 → 下游解析失敗（JSON 不完整、句子斷頭）

### 4. Anthropic 的 content array 設計更前瞻
- OpenAI 是單 string、tool_calls 在另一個欄位
- Anthropic 用 typed block 統一表達 text / tool_use / thinking / image
- 後面做 tool calling 會體會到差異

---

## 留下的觀察 / 疑問（第 1 小時末）

- [ ] OpenAI 的 `/v1/responses` 跟 `/v1/chat/completions` 差異？目前先學 chat/completions（業界相容性最高）
- [ ] Prompt caching 實際省多少？階段三實測
- [ ] 兩家 streaming 的 SSE 格式差異多大？第 4–5 小時做
- [ ] Tool calling 的協議怎麼長？第 6–7 小時做

---

## 給 Java abstraction 的設計提示（給未來的自己）

之後寫 `LlmClient` 介面時要處理的差異：
1. Header 拼裝方式不同 → 各 provider 自己組
2. Request body 結構不同 → 用 record 抽象成統一 `ChatRequest`，各 provider impl 自行轉換
3. Response 解析路徑不同 → 各 provider impl 抽出統一 `ChatResponse`
4. Token 欄位名映射 → 在 provider impl 層統一成 `TokenUsage(input, output)`
5. Stop reason 值映射 → 用 enum 抽象，各 provider 自行對應
6. System prompt 位置不同 → abstraction 層統一成 `ChatMessage(role=SYSTEM, ...)`，OpenAI impl 放進 messages、Anthropic impl 抽出來放頂層

## Role 補充

| Role | 用途 | 優先級 |
|------|------|--------|
| `system` | 設定 model 的角色、規則、行為（不是對話內容） | 高 |
| `user` | 使用者輸入 | 中 |
| `assistant` | model 過去的回答（自己塞回去做多輪對話） | 中 |
| `tool`（OpenAI）/ `tool_result` block（Anthropic） | 工具執行結果回傳 | — |

### Anthropic 把 system 抽到頂層
- OpenAI：system 是 messages 陣列的第一個元素
- Anthropic：system 是 request 頂層獨立欄位
- Anthropic 設計工程上更乾淨，messages 永遠只有 user/assistant 交替

## Temperature

控制輸出隨機性。背後是改變 next-token 機率分佈的形狀。

| 值 | 行為 |
|-----|------|
| 0 | 永遠選最高機率的字（接近 deterministic，但不保證 100%） |
| 0.5–0.8 | 自然對話的甜蜜區 |
| 1+ | 偏創意、發散 |
| 1.5+ | 開始容易胡言亂語 |

### 任務對應
- 結構化抽取 / JSON output：0 ~ 0.2
- 程式碼生成：0 ~ 0.3
- RAG QA：0.1 ~ 0.4
- 一般對話：0.5 ~ 0.8
- 創意寫作：0.8 ~ 1.2

### 範圍差異
- OpenAI: 0~2
- Anthropic: 0~1
- 同樣數值兩家內部行為不同，**不要直接拿一家的數值套到另一家**

### Eval 用
- temperature=0 + seed + 固定 model snapshot = 最大化可重現性
- 但即便如此 GPU 浮點誤差仍會造成微小差異