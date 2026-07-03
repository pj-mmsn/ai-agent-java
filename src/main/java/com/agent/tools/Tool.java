package com.agent.tools;

import java.util.Map;

/**
 * Tool — 工具接口（Java 版 Tool ABC）
 * <p>
 * 【Lesson 3-A：Java 工具系统】
 * <p>
 * 设计：Java 用 interface + default method 实现，
 * 和 Python 的 ABC（抽象基类）概念一致。
 * <p>
 * 每个工具需要：
 * 1. getName() + getDescription() — LLM 据此决定是否调用
 * 2. getParametersSchema() — JSON Schema 参数描述
 * 3. execute(Map<String, Object> args) — 执行逻辑
 * <p>
 * 对比 Python 版：Python 用 @abstractmethod 强制子类实现，
 * Java 用 interface 自动强制实现（编译时检查）。
 */
public interface Tool {

    String getName();
    String getDescription();
    Map<String, Object> getParametersSchema();

    /**
     * 执行工具
     * @param args LLM 传过来的参数（已从 JSON 解析）
     * @return 结果文本（会作为"观察"返回给 LLM）
     */
    String execute(Map<String, Object> args);

    /**
     * 安全执行：捕获所有异常，不让错误中断 Agent 循环
     */
    default String safeExecute(Map<String, Object> args) {
        try {
            return execute(args);
        } catch (Exception e) {
            return "工具 [" + getName() + "] 执行出错: " + e.getMessage();
        }
    }

    /**
     * 导出为 OpenAI Function Calling 格式
     */
    default Map<String, Object> toOpenAiSchema() {
        return Map.of(
            "type", "function",
            "function", Map.of(
                "name", getName(),
                "description", getDescription(),
                "parameters", getParametersSchema()
            )
        );
    }
}
