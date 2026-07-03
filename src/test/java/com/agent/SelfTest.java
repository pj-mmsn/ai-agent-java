package com.agent;

import com.agent.tools.*;
import com.agent.agent.Agent;
import com.agent.core.LlmClient;

/**
 * Java 项目自检（不需要真实 LLM API Key）
 */
public class SelfTest {

    static int passed = 0;
    static int failed = 0;

    static void check(String name, boolean condition, String detail) {
        if (condition) {
            passed++;
            System.out.println("  ✅ " + name);
        } else {
            failed++;
            System.out.println("  ❌ " + name + "  " + detail);
        }
    }

    public static void main(String[] args) {
        System.out.println("=".repeat(60));
        System.out.println("🔍 AI Agent Java — 全模块自检");
        System.out.println("=".repeat(60));

        // ===== 1. 工具系统 =====
        System.out.println("\n🔧 1. 工具系统测试");
        ToolRegistry registry = new ToolRegistry();

        Calculator calc = new Calculator();
        registry.register(calc);
        check("Calculator 注册", registry.names().contains("calculator"), "");

        Weather weather = new Weather();
        registry.register(weather);
        check("Weather 注册", registry.names().contains("get_weather"), "");

        WebSearch search = new WebSearch();
        registry.register(search);
        check("WebSearch 注册", registry.names().contains("web_search"), "");

        // 测试计算器
        String r1 = registry.execute("calculator",
                java.util.Map.of("expression", (Object) "2+3*4"));
        check("计算器: 2+3*4", r1.contains("14"), r1);

        String r2 = registry.execute("calculator",
                java.util.Map.of("expression", (Object) "2**10"));
        check("计算器: 2**10=1024", r2.contains("1024"), r2);

        // 测试安全
        String r3 = registry.execute("calculator",
                java.util.Map.of("expression", (Object) "__import__('os')"));
        check("计算器安全: 拦截危险操作", r3.contains("不安全"), r3);

        // 测试 Schema 导出
        var schemas = registry.getAllSchemas();
        check("Schema 导出", schemas.size() == 3, "");

        // ===== 2. Agent 结构 =====
        System.out.println("\n🤖 2. Agent 结构测试");
        // Agent 有 mock API key 就能创建
        LlmClient llm = new LlmClient("sk-test", "https://api.openai.com/v1", "gpt-4o-mini");
        Agent agent = new Agent(llm, registry);
        check("Agent 创建", agent != null, "");
        check("Agent messageCount 初始", agent.messageCount() >= 1, "");  // at least system prompt

        // ===== 3. 会话管理 =====
        System.out.println("\n💾 3. 会话管理测试");
        agent.newSession();
        check("newSession 后重置", agent.messageCount() == 1, "");  // only system prompt

        agent.remember("name", "测试用户");
        agent.remember("city", "北京");
        String profile = agent.getUserProfile();
        check("用户画像存储", profile.contains("测试用户") && profile.contains("北京"), profile);

        // ===== 4. Message 模型 =====
        System.out.println("\n📦 4. Message 模型测试");
        var msg1 = com.agent.core.Message.user("你好");
        check("Message.user()", "user".equals(msg1.getRole()) && "你好".equals(msg1.getContent()), "");

        var msg2 = com.agent.core.Message.system("系统提示");
        check("Message.system()", "system".equals(msg2.getRole()), "");

        var msg3 = com.agent.core.Message.tool("call_1", "calc", "结果: 42");
        check("Message.tool()", "tool".equals(msg3.getRole()) && "calc".equals(msg3.getName()), "");

        check("Message.toJson() 不报错", msg1.toJson().contains("你好"), msg1.toJson());

        // ===== 总结 =====
        System.out.println("\n" + "=".repeat(60));
        int total = passed + failed;
        System.out.printf("📊 测试结果: %d/%d 通过", passed, total);
        if (failed > 0) {
            System.out.printf("  ⚠️  %d 个失败\n", failed);
        } else {
            System.out.println("  🎉 全部通过！");
        }
        System.out.println("=".repeat(60));

        registry.shutdown();
    }
}
