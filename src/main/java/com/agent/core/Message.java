package com.agent.core;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Map;

/**
 * Message — 一条对话消息
 * <p>
 * 对应 OpenAI 协议的消息格式：{@code {role, content, tool_calls, ...}}
 * <p>
 * 设计：POJO + toJson()，不依赖任何框架，纯 Java 17+。
 * 对比 Python 版的 @dataclass，Java 用 record (Java 17+) 更简洁，
 * 但为了兼容更多 IDE 和便于添加方法，这里使用普通类。
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class Message {

    private String role;       // "system" | "user" | "assistant" | "tool"
    private String content;    // 文本内容
    private String name;       // 工具名（role="tool" 时）
    @JsonProperty("tool_call_id")
    private String toolCallId; // 工具调用 ID
    @JsonProperty("tool_calls")
    private List<ToolCall> toolCalls; // LLM 决定调用的工具

    private static final ObjectMapper MAPPER = new ObjectMapper();

    // ---- 构造器 ----

    public Message() {}

    public Message(String role, String content) {
        this.role = role;
        this.content = content;
    }

    // ---- 工厂方法 ----

    public static Message system(String content) {
        return new Message("system", content);
    }

    public static Message user(String content) {
        return new Message("user", content);
    }

    public static Message assistant(String content) {
        return new Message("assistant", content);
    }

    public static Message assistant(List<ToolCall> toolCalls) {
        Message msg = new Message("assistant", null);
        msg.toolCalls = toolCalls;
        return msg;
    }

    public static Message tool(String toolCallId, String toolName, String result) {
        Message msg = new Message("tool", result);
        msg.toolCallId = toolCallId;
        msg.name = toolName;
        return msg;
    }

    // ---- 工具调用内部类 ----

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class ToolCall {
        private String id;
        private String type = "function";
        private FunctionCall function;

        public ToolCall() {}

        public ToolCall(String id, String name, Map<String, Object> arguments) {
            this.id = id;
            this.function = new FunctionCall(name, MAPPER.valueToTree(arguments).toString());
        }

        public String getId() { return id; }
        public void setId(String id) { this.id = id; }
        public String getType() { return type; }
        public void setType(String type) { this.type = type; }
        public FunctionCall getFunction() { return function; }
        public void setFunction(FunctionCall function) { this.function = function; }

        /** 解析 arguments JSON 为 Map */
        @SuppressWarnings("unchecked")
        public Map<String, Object> arguments() {
            try {
                return MAPPER.readValue(function.arguments, Map.class);
            } catch (JsonProcessingException e) {
                throw new RuntimeException("解析工具参数失败", e);
            }
        }
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class FunctionCall {
        private String name;
        private String arguments;

        public FunctionCall() {}
        public FunctionCall(String name, String arguments) {
            this.name = name;
            this.arguments = arguments;
        }

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getArguments() { return arguments; }
        public void setArguments(String arguments) { this.arguments = arguments; }
    }

    // ---- JSON 方法 ----

    public String toJson() {
        try {
            return MAPPER.writeValueAsString(this);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("序列化 Message 失败", e);
        }
    }

    // ---- getters / setters ----

    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getToolCallId() { return toolCallId; }
    public void setToolCallId(String toolCallId) { this.toolCallId = toolCallId; }
    public List<ToolCall> getToolCalls() { return toolCalls; }
    public void setToolCalls(List<ToolCall> toolCalls) { this.toolCalls = toolCalls; }

    /** 是否有工具调用请求——ReAct 循环的关键判断 */
    public boolean hasToolCalls() {
        return toolCalls != null && !toolCalls.isEmpty();
    }

    @Override
    public String toString() {
        return "Message{role='" + role + "', content='" +
               (content != null ? content.substring(0, Math.min(content.length(), 60)) : "null") +
               "...'}";
    }
}
