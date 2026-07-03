package com.agent.agent;

import com.agent.core.LlmClient;
import com.agent.core.LlmResponse;
import com.agent.core.Message;
import com.agent.tools.ToolRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Agent — Java 版 ReAct 核心循环 ⭐
 * <p>
 * 【Lesson 4：Java 版 Agent 核心】
 * <p>
 * 这是整个项目最重要的类。它将 LLM、工具、记忆串联成
 * "思考→行动→观察→回答" 的闭环。
 * <p>
 * 与 Python 版的对比：
 * ┌─────────────────────┬──────────────────────┬──────────────────────┐
 * │ 概念                 │ Python               │ Java                 │
 * ├─────────────────────┼──────────────────────┼──────────────────────┤
 * │ 异步                 │ async/await          │ 同步 + 虚拟线程      │
 * │ 消息列表             │ list[Message]        │ List<Message>        │
 * │ 工具调用             │ asyncio.gather       │ CompletableFuture    │
 * │ 最大步数             │ Python config        │ final int MAX_STEPS  │
 * │ 错误处理             │ try/except           │ try/catch            │
 * │ 类型安全             │ 运行时（动态类型）   │ 编译时（静态类型）   │
 * └─────────────────────┴──────────────────────┴──────────────────────┘
 * <p>
 * 知识库指出：Spring AI 的 ChatClient 已经封装了 Function Calling，
 * 但理解底层循环仍然必要——就像会用 JdbcTemplate
 * 也要知道 SQL 怎么写。
 */
public class Agent {

    private static final Logger log = LoggerFactory.getLogger(Agent.class);

    // ---- 配置 ----
    private static final int MAX_STEPS = 8;
    private static final String SYSTEM_PROMPT = """
            你是一个智能助手，名叫"小智"。你有以下能力：
            
            ## 你的特点
            - 友好、耐心，能用中文自然交流
            - 对于需要实时信息或计算的问题，会主动使用工具
            - 回答简洁明了，不啰嗦
            - 信息不足时诚实说明，不编造
            
            ## 工具使用规则
            1. 不确定的信息要搜索验证
            2. 数学计算用计算器
            3. 工具结果出来后，用自然语言整合成回答
            4. 信息足够就立即回答，不要无谓调用工具
            """;

    // ---- 核心组件 ----
    private final LlmClient llm;
    private final ToolRegistry tools;
    private final List<Message> messages;         // 对话历史（短期记忆）
    private final Map<String, String> userFacts;  // 用户画像（长期记忆）

    public Agent(LlmClient llm, ToolRegistry tools) {
        this.llm = llm;
        this.tools = tools;
        this.messages = new ArrayList<>();
        this.userFacts = new HashMap<>();
        // 初始化：加入系统提示词
        this.messages.add(Message.system(SYSTEM_PROMPT));
    }

    // ================================================================
    // 核心方法：Agent.run()
    // ================================================================

    /**
     * 处理用户输入，返回 Agent 的最终回答
     * <p>
     * 流程：加入记忆 → ReAct循环 → 返回回答 → 加入记忆
     *
     * @param userInput 用户说的话
     * @return Agent 的回答
     */
    public String run(String userInput) {
        // 1. 加入短期记忆
        messages.add(Message.user(userInput));

        // 2. ReAct 循环（思考→行动→观察）
        String answer = reactLoop();

        // 3. 加入短期记忆
        messages.add(Message.assistant(answer));

        return answer;
    }

    // ================================================================
    // ReAct 循环
    // ================================================================

    /**
     * ReAct 核心循环
     * <p>
     * while (step < MAX_STEPS) {
     *     response = llm.chat(messages, tools)
     *     if (response.hasToolCalls) {
     *         执行工具 → 结果加入 messages → 继续
     *     } else {
     *         return response.content  // 最终回答
     *     }
     * }
     * <p>
     * 这是整个 Agent 的"灵魂"——不到 30 行的核心逻辑。
     */
    private String reactLoop() {
        List<Map<String, Object>> toolSchemas = tools.getAllSchemas();

        for (int step = 1; step <= MAX_STEPS; step++) {
            log.debug("[Agent] ReAct 步骤 {}/{}", step, MAX_STEPS);

            // === THINK: 调用 LLM ===
            LlmResponse response = llm.chat(messages,
                    toolSchemas.isEmpty() ? null : toolSchemas);

            if (response.isError()) {
                return "出错了: " + response.getErrorMessage();
            }

            // === 判断：有工具调用？===
            if (!response.hasToolCalls()) {
                // 没有工具调用 → 这是最终回答
                log.debug("[Agent] LLM 给出最终回答（步骤 {}）", step);
                return response.getContent() != null
                        ? response.getContent()
                        : "我无法确定如何回答，请再试一次。";
            }

            // === ACT: LLM 想调用工具 ===
            List<LlmClient.ToolCallResult> toolCalls = response.getToolCalls();
            log.debug("[Agent] 执行工具: {}",
                    toolCalls.stream().map(LlmClient.ToolCallResult::name)
                            .collect(Collectors.joining(", ")));

            // 把"我想调用工具"加入消息
            messages.add(Message.assistant(
                    toolCalls.stream().map(tc ->
                            new Message.ToolCall(tc.id(), tc.name(), tc.arguments())
                    ).collect(Collectors.toList())
            ));

            // 执行工具（并行）
            List<Map<String, String>> results = tools.executeAll(
                    toolCalls.stream().map(tc -> Map.of(
                            "id", (Object) tc.id(),
                            "name", (Object) tc.name(),
                            "arguments", (Object) tc.arguments()
                    )).collect(Collectors.toList())
            );

            // === OBSERVE: 把结果加入消息 ===
            for (Map<String, String> r : results) {
                messages.add(Message.tool(
                        r.get("tool_call_id"),
                        r.get("name"),
                        r.get("result")
                ));
                log.debug("[Agent] 观察 ({}): {}",
                        r.get("name"),
                        r.get("result").substring(0, Math.min(r.get("result").length(), 80)));
            }

            // 回到循环——LLM 会在下一轮看到工具结果
        }

        // 达到最大步数
        log.warn("[Agent] 达到最大步数 {}，强制要求回答", MAX_STEPS);
        messages.add(Message.user("请根据以上工具执行结果，整合成最终回答。不要再调用工具了。"));
        LlmResponse finalResp = llm.chat(messages, null);  // 不给工具
        return finalResp.getContent() != null
                ? finalResp.getContent()
                : "抱歉，处理超时了。";
    }

    // ================================================================
    // 记忆管理
    // ================================================================

    /** 清空对话历史（新会话） */
    public void newSession() {
        messages.clear();
        messages.add(Message.system(SYSTEM_PROMPT));
        log.info("新会话已创建");
    }

    /** 记住用户信息（长期记忆） */
    public void remember(String key, String value) {
        userFacts.put(key, value);
        log.info("记住了: {} = {}", key, value);
    }

    /** 获取用户画像文本 */
    public String getUserProfile() {
        if (userFacts.isEmpty()) return "";
        return userFacts.entrySet().stream()
                .map(e -> "- " + e.getKey() + ": " + e.getValue())
                .collect(Collectors.joining("\n"));
    }

    /** 保存对话历史到文件 */
    public void saveHistory(Path filePath) throws IOException {
        StringBuilder sb = new StringBuilder();
        for (Message m : messages) {
            sb.append("[").append(m.getRole()).append("] ")
              .append(m.getContent() != null ? m.getContent() : "(工具调用)")
              .append("\n");
        }
        Files.writeString(filePath, sb.toString());
    }

    /** 对话历史消息数 */
    public int messageCount() {
        return messages.size();
    }
}
