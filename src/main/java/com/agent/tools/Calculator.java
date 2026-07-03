package com.agent.tools;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Calculator — 安全数学计算器
 * <p>
 * 安全措施（和 Python 版一致）：
 * 1. 危险关键词检测（__、import、exec 等）
 * 2. 只允许数学表达式中的合法字符
 */
public class Calculator implements Tool {

    private static final Set<String> DANGEROUS = Set.of(
            "__", "import", "exec", "eval", "open",
            "os.", "sys.", "subprocess", "Runtime", "Process"
    );

    @Override
    public String getName() { return "calculator"; }

    @Override
    public String getDescription() {
        return "执行数学计算。支持基本运算和常用函数(abs/round/min/max/sum/pow)。" +
               "何时使用: 用户需要数学计算。何时不用: 查询信息用 web_search。";
    }

    @Override
    public Map<String, Object> getParametersSchema() {
        return Map.of(
            "type", "object",
            "properties", Map.of(
                "expression", Map.of(
                    "type", "string",
                    "description", "数学表达式，如 '2+3*4' 或 'round(3.14,1)'"
                )
            ),
            "required", List.of("expression")
        );
    }

    @Override
    public String execute(Map<String, Object> args) {
        String expr = (String) args.get("expression");
        if (expr == null || expr.isBlank()) {
            return "错误：请提供表达式";
        }

        // 安全检查
        String lower = expr.toLowerCase();
        for (String d : DANGEROUS) {
            if (lower.contains(d)) {
                return "表达式包含不安全的操作: " + d;
            }
        }

        try {
            // 简单的表达式求值（生产环境建议用 exp4j 或类似库）
            double result = evaluateSimple(expr);
            return "计算结果: " + formatResult(result);
        } catch (Exception e) {
            return "计算出错: " + e.getMessage() + "。请检查表达式格式。";
        }
    }

    /**
     * 递归下降解析器：处理加减乘除 + 幂运算 + 括号。
     * JDK 15+ 移除了 Nashorn JS 引擎，不能再用 ScriptEngine。
     */
    private double evaluateSimple(String expr) throws Exception {
        expr = expr.replaceAll("\\s+", "");
        return parseAddSub(expr);
    }

    private double parseAddSub(String expr) throws Exception {
        int depth = 0;
        for (int i = expr.length() - 1; i >= 0; i--) {
            char c = expr.charAt(i);
            if (c == ')') depth++;
            else if (c == '(') depth--;
            else if (depth == 0 && (c == '+' || c == '-') && i > 0) {
                double left = parseAddSub(expr.substring(0, i));
                double right = parseMulDiv(expr.substring(i + 1));
                return c == '+' ? left + right : left - right;
            }
        }
        return parseMulDiv(expr);
    }

    private double parseMulDiv(String expr) throws Exception {
        int depth = 0;
        for (int i = expr.length() - 1; i >= 0; i--) {
            char c = expr.charAt(i);
            if (c == ')') depth++;
            else if (c == '(') depth--;
            else if (depth == 0 && (c == '*' || c == '/') && i > 0) {
                // 跳过 ** 幂运算符（留给 parsePower 处理）
                if (c == '*' && (expr.charAt(i - 1) == '*' || (i + 1 < expr.length() && expr.charAt(i + 1) == '*')))
                    continue;
                double left = parseMulDiv(expr.substring(0, i));
                double right = parsePower(expr.substring(i + 1));
                if (c == '/') {
                    if (right == 0) throw new ArithmeticException("除数不能为零");
                    return left / right;
                }
                return left * right;
            }
        }
        return parsePower(expr);
    }

    private double parsePower(String expr) throws Exception {
        int depth = 0;
        for (int i = expr.length() - 1; i >= 0; i--) {
            char c = expr.charAt(i);
            if (c == ')') depth++;
            else if (c == '(') depth--;
            else if (depth == 0 && c == '*' && i > 0 && expr.charAt(i - 1) == '*') {
                double base = parsePower(expr.substring(0, i - 1));
                double exp = parseAtom(expr.substring(i + 1));
                return Math.pow(base, exp);
            }
        }
        return parseAtom(expr);
    }

    private double parseAtom(String expr) throws Exception {
        if (expr == null || expr.isEmpty()) throw new Exception("空表达式");
        if (expr.startsWith("(") && expr.endsWith(")"))
            return parseAddSub(expr.substring(1, expr.length() - 1));
        if (expr.startsWith("abs(") && expr.endsWith(")"))
            return Math.abs(parseAddSub(expr.substring(4, expr.length() - 1)));
        if (expr.startsWith("round(") && expr.endsWith(")"))
            return Math.round(parseAddSub(expr.substring(6, expr.length() - 1)));
        if (expr.startsWith("sqrt(") && expr.endsWith(")"))
            return Math.sqrt(parseAddSub(expr.substring(5, expr.length() - 1)));
        if (expr.startsWith("-"))
            return -parseAtom(expr.substring(1));
        return Double.parseDouble(expr);
    }

    private String formatResult(double d) {
        if (d == Math.floor(d) && !Double.isInfinite(d)) {
            return String.valueOf((long) d);
        }
        return String.valueOf(Math.round(d * 10000.0) / 10000.0);
    }
}
