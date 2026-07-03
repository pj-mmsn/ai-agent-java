package com.agent.cli;

import com.agent.agent.Agent;
import com.agent.core.LlmClient;
import com.agent.tools.*;

import java.util.Scanner;

/**
 * Java Agent 命令行交互入口
 * <p>
 * 【Lesson 5：CLI 界面】
 * <p>
 * 最简 CLI——用 Scanner 读取输入，Agent 返回回答。
 * 生产环境可以用 Spring Shell 或 JLine 做更丰富的交互。
 */
public class ChatApp {

    public static void main(String[] args) {
        // ---- 配置 ----
        String apiKey = System.getenv("LLM_API_KEY");
        String baseUrl = System.getenv().getOrDefault(
                "LLM_BASE_URL", "https://api.openai.com/v1");
        String model = System.getenv().getOrDefault(
                "LLM_MODEL", "gpt-4o-mini");

        if (apiKey == null || apiKey.isBlank()) {
            System.out.println("""
                    ⚠️  未检测到 LLM_API_KEY 环境变量！
                    
                    请设置环境变量：
                      export LLM_API_KEY=sk-your-key-here
                      export LLM_BASE_URL=https://api.openai.com/v1  (可选)
                      export LLM_MODEL=gpt-4o-mini                   (可选)
                    
                    常见配置：
                      DeepSeek:  LLM_BASE_URL=https://api.deepseek.com/v1  LLM_MODEL=deepseek-chat
                      智谱GLM:  LLM_BASE_URL=https://open.bigmodel.cn/api/paas/v4  LLM_MODEL=glm-4-flash
                    """);
            System.exit(1);
        }

        // ---- 创建组件 ----
        System.out.println("🤖 正在初始化 Java Agent...");

        LlmClient llm = new LlmClient(apiKey, baseUrl, model);

        ToolRegistry registry = new ToolRegistry();
        registry.registerAll(
                new Calculator(),
                new WebSearch(),
                new Weather()
        );

        Agent agent = new Agent(llm, registry);

        System.out.println("✅ Agent 就绪！工具: " + registry.names());
        System.out.println("   输入 /help 查看命令，输入 /quit 退出\n");

        // ---- 交互循环 ----
        Scanner scanner = new Scanner(System.in);

        while (true) {
            System.out.print("\n👤 你: ");
            String input = scanner.nextLine().trim();

            if (input.isEmpty()) continue;

            // 命令处理
            if (input.startsWith("/")) {
                if ("/quit".equals(input) || "/q".equals(input)) {
                    System.out.println("👋 再见！");
                    break;
                } else if ("/help".equals(input)) {
                    printHelp();
                } else if ("/new".equals(input)) {
                    agent.newSession();
                    System.out.println("✅ 新会话已创建");
                } else if ("/tools".equals(input)) {
                    System.out.println("🔧 可用工具: " + registry.names());
                } else if ("/profile".equals(input)) {
                    String profile = agent.getUserProfile();
                    System.out.println(profile.isEmpty() ? "暂无用户画像" : profile);
                } else {
                    System.out.println("未知命令: " + input + "，输入 /help 查看帮助");
                }
                continue;
            }

            // 正常对话
            System.out.print("🤖 小智: ");
            long start = System.currentTimeMillis();
            String answer = agent.run(input);
            long elapsed = System.currentTimeMillis() - start;

            System.out.println(answer);
            System.out.printf("   ⏱️  (%.1fs, %d 条消息)\n",
                    elapsed / 1000.0, agent.messageCount());
        }

        scanner.close();
        registry.shutdown();
    }

    private static void printHelp() {
        System.out.println("""
                
                📋 可用命令:
                  /help     - 显示帮助
                  /new      - 开始新会话
                  /tools    - 查看可用工具
                  /profile  - 查看用户画像
                  /quit     - 退出
                
                直接输入问题即可与 Agent 对话。
                """);
    }
}
