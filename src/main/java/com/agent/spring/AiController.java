package com.agent.spring;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;

import java.util.Map;

/**
 * AI REST Controller — Spring AI 风格的 API
 * <p>
 * 只用 Spring AI 的 ChatClient，几行代码搞定 Function Calling。
 * 对比原生版 Agent.java 的 200 行 ReAct 循环，这里是框架的力量。
 */
@RestController
@RequestMapping("/ai")
public class AiController {

    private static final Logger log = LoggerFactory.getLogger(AiController.class);

    private final ChatClient chatClient;

    public AiController(ChatClient.Builder builder) {
        this.chatClient = builder.build();
    }

    /**
     * 普通对话
     * GET /ai/chat?q=今天北京天气怎么样？
     */
    @GetMapping("/chat")
    public Map<String, String> chat(@RequestParam String q) {
        log.info("收到问题: {}", q);
        String answer = chatClient.prompt()
                .user(q)
                .call()
                .content();
        return Map.of("question", q, "answer", answer != null ? answer : "");
    }

    /**
     * 流式对话 (SSE)
     * GET /ai/stream?q=写一首关于春天的诗
     * <p>
     * 返回 Server-Sent Events 流，前端用 EventSource 接收。
     * 这是知识库强调的"Java 异步优势"——Flux/WebFlux 天然支持。
     */
    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> stream(@RequestParam String q) {
        log.info("流式请求: {}", q);
        return chatClient.prompt()
                .user(q)
                .stream()
                .content();
    }
}
