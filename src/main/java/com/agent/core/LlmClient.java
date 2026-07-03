package com.agent.core;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * LLM Client — Java 原生 HTTP 调用大模型
 * <p>
 * 【Lesson 1：Java 版 LLM API 封装】
 * <p>
 * 只用 Java 11+ 的 java.net.http.HttpClient，零外部框架依赖。
 * 所有 LLM API 本质就是 POST JSON → 解析 JSON。
 * <p>
 * 知识点：
 * - HttpClient 的创建和复用（连接池、超时配置）
 * - Jackson ObjectMapper 处理 JSON 请求/响应
 * - OpenAI 兼容协议的 messages 格式
 * - Function Calling 的双向解析
 * <p>
 * 对比 Python 版：Python 用 aiohttp + async/await，
 * Java 的 HttpClient 支持同步和异步两种模式。
 */
public class LlmClient {

    private static final Logger log = LoggerFactory.getLogger(LlmClient.class);

    private final String apiKey;
    private final String baseUrl;
    private final String model;
    private final HttpClient httpClient;
    private final ObjectMapper mapper;

    // 默认配置
    private double temperature = 0.7;
    private int maxTokens = 4096;

    public LlmClient(String apiKey, String baseUrl, String model) {
        this.apiKey = apiKey;
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.model = model;
        this.mapper = new ObjectMapper();

        // 复用 HttpClient（连接池模式，不要每次请求都 new）
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(30))
                .build();

        log.info("LLM Client 已就绪: model={}, baseUrl={}", model, this.baseUrl);
    }

    // ----------------------------------------------------------------
    // 同步对话（用于 ReAct 循环中的工具调用判定）
    // ----------------------------------------------------------------

    /**
     * 发送消息给 LLM，返回响应（支持 Function Calling）
     *
     * @param messages 对话历史
     * @param tools    可用工具列表（JSON Schema），传 null 表示不允许工具调用
     * @return LLM 响应（包含 content 和 tool_calls）
     */
    public LlmResponse chat(List<Message> messages, List<Map<String, Object>> tools) {
        try {
            // 1. 构造请求体
            Map<String, Object> body = new HashMap<>();
            body.put("model", model);
            body.put("messages", messages);
            body.put("temperature", temperature);
            body.put("max_tokens", maxTokens);
            if (tools != null && !tools.isEmpty()) {
                body.put("tools", tools);
            }

            String json = mapper.writeValueAsString(body);

            // 2. 发送 HTTP POST
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + "/chat/completions"))
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + apiKey)
                    .POST(HttpRequest.BodyPublishers.ofString(json))
                    .timeout(Duration.ofSeconds(120))
                    .build();

            log.debug("→ LLM 请求: {} messages, {} tools",
                    messages.size(), tools != null ? tools.size() : 0);

            HttpResponse<String> response = httpClient.send(request,
                    HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() != 200) {
                log.error("LLM API 错误: {} {}", response.statusCode(), response.body());
                return LlmResponse.error("API 错误: " + response.statusCode());
            }

            // 3. 解析响应
            return parseResponse(response.body());

        } catch (IOException | InterruptedException e) {
            log.error("LLM 调用失败", e);
            return LlmResponse.error("调用失败: " + e.getMessage());
        }
    }

    // ----------------------------------------------------------------
    // 响应解析
    // ----------------------------------------------------------------

    /**
     * 解析 OpenAI 兼容格式的 JSON 响应
     * <p>
     * 响应结构:
     * {
     *   "choices": [{
     *     "message": {
     *       "role": "assistant",
     *       "content": "...",
     *       "tool_calls": [{...}]
     *     },
     *     "finish_reason": "stop" | "tool_calls"
     *   }]
     * }
     */
    private LlmResponse parseResponse(String json) {
        try {
            JsonNode root = mapper.readTree(json);
            JsonNode choice = root.path("choices").get(0);
            JsonNode message = choice.path("message");
            String finishReason = choice.path("finish_reason").asText("");

            String content = message.has("content") && !message.get("content").isNull()
                    ? message.get("content").asText() : null;

            // 解析 tool_calls
            List<ToolCallResult> toolCalls = new ArrayList<>();
            if (message.has("tool_calls")) {
                for (JsonNode tc : message.get("tool_calls")) {
                    String id = tc.path("id").asText();
                    String name = tc.path("function").path("name").asText();
                    String argsJson = tc.path("function").path("arguments").asText();

                    @SuppressWarnings("unchecked")
                    Map<String, Object> args = mapper.readValue(argsJson, Map.class);

                    toolCalls.add(new ToolCallResult(id, name, args));
                }
            }

            return new LlmResponse(content, toolCalls, finishReason);

        } catch (JsonProcessingException e) {
            log.error("JSON 解析失败", e);
            return LlmResponse.error("JSON 解析失败: " + e.getMessage());
        }
    }

    // ----------------------------------------------------------------
    // 配置
    // ----------------------------------------------------------------

    public void setTemperature(double temperature) { this.temperature = temperature; }
    public void setMaxTokens(int maxTokens) { this.maxTokens = maxTokens; }

    public String getModel() { return model; }

    // ================================================================
    // 内部类
    // ================================================================

    /**
     * 工具调用结果（LLM 返回的 tool_call 解析后）
     */
    public record ToolCallResult(String id, String name, Map<String, Object> arguments) {
        @Override
        public String toString() {
            return name + "(" + arguments + ")";
        }
    }
}
