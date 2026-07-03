package com.agent.spring;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Spring Boot 入口
 * <p>
 * 启动方式：mvn spring-boot:run
 * <p>
 * REST API：
 *   GET  /ai/chat?q=你好        → 普通对话
 *   GET  /ai/stream?q=你好      → 流式对话 (SSE)
 */
@SpringBootApplication
public class AgentApplication {

    public static void main(String[] args) {
        SpringApplication.run(AgentApplication.class, args);
    }
}
