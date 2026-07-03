package com.agent.tools;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;

/**
 * WebSearch — 网络搜索（DuckDuckGo 免费 API）
 */
public class WebSearch implements Tool {

    private static final HttpClient HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    @Override
    public String getName() { return "web_search"; }

    @Override
    public String getDescription() {
        return "在网络上搜索信息。何时使用: 需要最新信息、查找资料、验证事实。" +
               "何时不用: 数学计算用 calculator，查天气用 get_weather。";
    }

    @Override
    public Map<String, Object> getParametersSchema() {
        return Map.of(
            "type", "object",
            "properties", Map.of(
                "query", Map.of("type", "string", "description", "搜索关键词"),
                "max_results", Map.of("type", "integer", "description", "最大结果数(默认3, 最多5)")
            ),
            "required", List.of("query")
        );
    }

    @Override
    public String execute(Map<String, Object> args) {
        String query = (String) args.getOrDefault("query", "");
        int maxResults = Math.min(
                ((Number) args.getOrDefault("max_results", 3)).intValue(), 5);

        try {
            String encoded = URLEncoder.encode(query, StandardCharsets.UTF_8);
            String url = "https://html.duckduckgo.com/html/?q=" + encoded;

            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .header("User-Agent", "Mozilla/5.0 (compatible; AgentBot/1.0)")
                    .timeout(Duration.ofSeconds(10))
                    .GET()
                    .build();

            HttpResponse<String> resp = HTTP.send(req, HttpResponse.BodyHandlers.ofString());
            String html = resp.body();

            // 简易 HTML 提取（生产用 Jsoup）
            StringBuilder sb = new StringBuilder("搜索结果: " + query + "\n\n");
            int count = 0;
            for (String line : html.split("\n")) {
                if (line.contains("result__snippet") && count < maxResults) {
                    String snippet = line.replaceAll("<[^>]+>", "").trim();
                    if (snippet.length() > 10) {
                        count++;
                        sb.append(count).append(". ").append(snippet).append("\n");
                    }
                }
            }

            if (count == 0) {
                sb.append("未找到相关结果。");
            }
            return sb.toString();

        } catch (Exception e) {
            return "搜索失败: " + e.getMessage();
        }
    }
}
