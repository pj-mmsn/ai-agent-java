package com.agent.spring;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Spring AI 配置
 * <p>
 * 【Spring AI 路线】—— 对标 Python 版的 LangChain 用法。
 * <p>
 * 知识库指出：Spring AI 的设计哲学 = Spring Data。
 * 定义接口（ChatClient）→ 配置实现（application.yml）→ 注入使用。
 * <p>
 * 和原生版的核心区别：
 * ┌──────────────┬─────────────────────┬────────────────────┐
 * │ 功能          │ 原生版              │ Spring AI 版       │
 * ├──────────────┼─────────────────────┼────────────────────┤
 * │ 调 LLM       │ HttpClient + JSON   │ ChatClient.call()  │
 * │ Function Call│ 手动 JSON 解析      │ 自动反序列化       │
 * │ 流式输出     │ Flux (手动)         │ .stream().content()│
 * │ 配置切换     │ 改代码              │ 改 yml（热切换）   │
 * │ 依赖         │ 零框架依赖          │ Spring Boot 全家桶 │
 * └──────────────┴─────────────────────┴────────────────────┘
 * <p>
 * 学习建议：先理解原生版（知道"怎么做的"），
 * 再用 Spring AI 版（享受"开箱即用"）。
 */
@Configuration
public class SpringAiConfig {

    private static final Logger log = LoggerFactory.getLogger(SpringAiConfig.class);

    @Bean
    public ChatClient chatClient(ChatClient.Builder builder) {
        log.info("Spring AI ChatClient 已就绪");
        return builder.build();
    }
}
