# 🤖 AI Agent Java — 从零构建你的第一个 Java AI Agent

> **一句话**：用你熟悉的 Java 理解 AI Agent 底层原理。原生 HTTP 路线（理解原理）+ Spring AI 路线（生产标准），双轨并行。

---

## 为什么要有 Java 版？

Python 版教你"Agent 是什么"，Java 版教你"Java 项目里怎么集成 Agent"。

| | Python 版 | Java 版 |
|---|----------|--------|
| 目标 | 理解 Agent 核心原理 | 理解 Java 集成 AI 的方式 |
| 框架 | 零框架、纯手写 | 原生 HTTP + Spring AI 双路线 |
| 异步 | async/await | 虚拟线程 + CompletableFuture |
| 部署 | FastAPI | **Spring Boot（你的主场）** |
| 适用 | 快速原型、研究 | 企业后端集成 |

---

## 项目结构

```
ai-agent-java/
├── pom.xml                                  # Maven 依赖
├── .env.example                             # 环境变量模板
│
├── src/main/java/com/agent/
│   ├── core/                                # 【Lesson 1】原生 HTTP LLM Client
│   │   ├── LlmClient.java                   #   HttpClient + Jackson 调 LLM
│   │   ├── Message.java                     #   消息 POJO（含 Function Calling）
│   │   └── LlmResponse.java                 #   响应封装
│   │
│   ├── tools/                               # 【Lesson 3】工具系统
│   │   ├── Tool.java                        #   工具接口（替代 Python ABC）
│   │   ├── ToolRegistry.java               #   注册中心 + 并行执行
│   │   ├── Calculator.java                  #   安全计算器
│   │   ├── WebSearch.java                   #   网络搜索
│   │   └── Weather.java                     #   天气查询
│   │
│   ├── agent/                               # 【Lesson 4】Agent 核心 ⭐
│   │   └── Agent.java                       #   ReAct 循环（~120行）
│   │
│   ├── cli/                                 # 【Lesson 5】CLI
│   │   └── ChatApp.java                     #   命令行交互
│   │
│   └── spring/                              # 【Lesson 6】Spring AI 对照
│       ├── AgentApplication.java            #   Spring Boot 入口
│       ├── SpringAiConfig.java              #   ChatClient Bean
│       └── AiController.java               #   REST API（SSE 流式）
│
└── src/main/resources/
    └── application.yml                       # Spring AI 配置
```

---

## 快速开始

### 原生 HTTP 路线（不需要 Spring）

```bash
# 1. 编译
cd ai-agent-java
mvn compile

# 2. 设置环境变量
export LLM_API_KEY=sk-your-key
export LLM_BASE_URL=https://api.deepseek.com/v1
export LLM_MODEL=deepseek-chat

# 3. 运行 CLI
mvn exec:java -Dexec.mainClass="com.agent.cli.ChatApp"
```

### Spring AI 路线（体验生产级集成）

```bash
# 1. 配置 application.yml 或环境变量
export LLM_API_KEY=sk-your-key

# 2. 启动 Spring Boot
mvn spring-boot:run

# 3. 测试 API
curl "http://localhost:8080/ai/chat?q=今天北京天气怎么样？"
curl "http://localhost:8080/ai/stream?q=写一首诗"
```

---

## 双路线对比：理解原理 vs 生产实践

| 功能 | 原生 HTTP 路线 | Spring AI 路线 |
|------|--------------|---------------|
| 调 LLM | `HttpClient.send()` + 手写 JSON | `chatClient.call()` 一行 |
| Function Calling | 手写 JSON Schema + 解析 tool_calls | `@Tool` 注解自动处理 |
| 流式输出 | SSE 手写 | `.stream().content()` |
| 配置切换 | 改代码 | 改 `application.yml`（热切换） |
| Docker 部署 | 手写 Dockerfile | `mvn spring-boot:build-image` |

**建议学习顺序**：先看原生版（理解底层），再看 Spring AI 版（知道框架做了什么）。

---

## 两种路线对应的知识库参考资料

| 知识库文档 | 对应代码 |
|-----------|---------|
| `Java手册/06-AI与Agent/16-Java LLM API调用.md` | `core/LlmClient.java` |
| `Java手册/06-AI与Agent/15-Spring AI实战.md` | `spring/AiController.java` |
| `Java手册/06-AI与Agent/18-Java AI项目实战模式.md` | SSE 流式 + 异步并发 |
| `Java手册/06-AI与Agent/01-Agent核心概念.md` | `agent/Agent.java` |
| `Java手册/06-AI与Agent/04-工具调用.md` | `tools/Tool.java` + `ToolRegistry.java` |
