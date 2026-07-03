package com.agent.core;

import java.util.Collections;
import java.util.List;

/**
 * LLM 响应封装
 * <p>
 * 统一 LLM 的返回格式，方便上层判断：
 * - 有 toolCalls → Agent 去执行工具
 * - 只有 content → 这就是最终回答
 */
public class LlmResponse {

    private final String content;
    private final List<LlmClient.ToolCallResult> toolCalls;
    private final String finishReason;
    private final boolean error;
    private final String errorMessage;

    // 正常响应
    public LlmResponse(String content,
                       List<LlmClient.ToolCallResult> toolCalls,
                       String finishReason) {
        this.content = content;
        this.toolCalls = toolCalls != null ? toolCalls : Collections.emptyList();
        this.finishReason = finishReason != null ? finishReason : "";
        this.error = false;
        this.errorMessage = null;
    }

    // 错误响应
    private LlmResponse(String errorMessage) {
        this.content = null;
        this.toolCalls = Collections.emptyList();
        this.finishReason = "error";
        this.error = true;
        this.errorMessage = errorMessage;
    }

    public static LlmResponse error(String message) {
        return new LlmResponse(message);
    }

    // ---- 便捷方法 ----

    /** LLM 是否请求了工具调用 */
    public boolean hasToolCalls() {
        return !toolCalls.isEmpty();
    }

    /** 是否为错误响应 */
    public boolean isError() {
        return error;
    }

    // ---- getters ----

    public String getContent() { return content; }
    public List<LlmClient.ToolCallResult> getToolCalls() { return toolCalls; }
    public String getFinishReason() { return finishReason; }
    public String getErrorMessage() { return errorMessage; }

    @Override
    public String toString() {
        if (error) return "Error: " + errorMessage;
        if (hasToolCalls()) return "ToolCalls: " + toolCalls;
        return "Content: " + (content != null ? content.substring(0, Math.min(content.length(), 80)) : "null");
    }
}
