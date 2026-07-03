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
 * Weather — 天气查询（wttr.in 免费 API）
 */
public class Weather implements Tool {

    private static final HttpClient HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    @Override
    public String getName() { return "get_weather"; }

    @Override
    public String getDescription() {
        return "查询指定城市的天气。支持中英文城市名。";
    }

    @Override
    public Map<String, Object> getParametersSchema() {
        return Map.of(
            "type", "object",
            "properties", Map.of(
                "city", Map.of("type", "string", "description", "城市名称，如 '北京'、'shanghai'")
            ),
            "required", List.of("city")
        );
    }

    @Override
    public String execute(Map<String, Object> args) {
        String city = (String) args.getOrDefault("city", "北京");
        try {
            String encoded = URLEncoder.encode(city, StandardCharsets.UTF_8);
            String url = "https://wttr.in/" + encoded + "?format=%C+%t+%h+%w&lang=zh";

            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .header("User-Agent", "curl/7.0")
                    .timeout(Duration.ofSeconds(5))
                    .GET()
                    .build();

            HttpResponse<String> resp = HTTP.send(req, HttpResponse.BodyHandlers.ofString());
            String weather = resp.body().strip();

            if (weather.isBlank() || weather.contains("Unknown")) {
                return "找不到城市 '" + city + "' 的天气信息。";
            }

            return city + " 当前天气: " + weather;

        } catch (Exception e) {
            return "天气查询失败: " + e.getMessage();
        }
    }
}
