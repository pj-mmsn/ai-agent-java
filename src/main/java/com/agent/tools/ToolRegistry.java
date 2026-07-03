package com.agent.tools;

import java.util.*;
import java.util.concurrent.*;
import java.util.stream.Collectors;

/**
 * ToolRegistry — 工具注册中心
 * <p>
 * 【Lesson 3-B：Java 版工具注册中心】
 * <p>
 * 维护工具名 → Tool 实例的映射。Agent 通过它：
 * 1. 获取所有工具 schema → 传给 LLM
 * 2. 按名字执行工具 → 得到结果
 * <p>
 * 支持并行执行多个工具（用 CompletableFuture），
 * 这是 Java 的并发优势——内置线程池，比 Python asyncio 更直观。
 */
public class ToolRegistry {

    private final Map<String, Tool> tools = new ConcurrentHashMap<>();
    private final ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();

    /** 注册一个工具 */
    public void register(Tool tool) {
        tools.put(tool.getName(), tool);
    }

    /** 批量注册 */
    public void registerAll(Tool... toolList) {
        for (Tool t : toolList) register(t);
    }

    /** 按名字查找工具 */
    public Optional<Tool> get(String name) {
        return Optional.ofNullable(tools.get(name));
    }

    /** 列出所有工具名 */
    public Set<String> names() {
        return tools.keySet();
    }

    /** 所有工具的 Function Calling schema */
    public List<Map<String, Object>> getAllSchemas() {
        return tools.values().stream()
                .map(Tool::toOpenAiSchema)
                .collect(Collectors.toList());
    }

    /** 执行工具（同步） */
    public String execute(String name, Map<String, Object> arguments) {
        Tool tool = tools.get(name);
        if (tool == null) {
            return "工具 '" + name + "' 不存在。可用工具: " + names();
        }
        return tool.safeExecute(arguments);
    }

    /**
     * 并行执行多个工具调用
     * <p>
     * LLM 可能一次请求多个工具（如"查北京和上海天气"）。
     * 用 CompletableFuture 并行执行，比串行快 2-3 倍。
     * <p>
     * 对比 Python 的 asyncio.gather——Java 的可比它简单多了。
     */
    public List<Map<String, String>> executeAll(List<Map<String, Object>> toolCalls) {
        List<CompletableFuture<Map<String, String>>> futures = toolCalls.stream()
                .map(tc -> CompletableFuture.supplyAsync(() -> {
                    String id = (String) tc.get("id");
                    String name = (String) tc.get("name");
                    @SuppressWarnings("unchecked")
                    Map<String, Object> args = (Map<String, Object>) tc.get("arguments");
                    String result = execute(name, args);
                    return Map.of("tool_call_id", id, "name", name, "result", result);
                }, executor))
                .collect(Collectors.toList());

        return futures.stream()
                .map(CompletableFuture::join)  // 等待所有完成
                .collect(Collectors.toList());
    }

    /** 关闭线程池 */
    public void shutdown() {
        executor.shutdown();
    }
}
