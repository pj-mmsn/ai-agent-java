# ============================================
# Java Agent Dockerfile — 多阶段构建
# ============================================
# 构建: docker build -t ai-agent-java .
# 运行: docker run -p 8080:8080 -e LLM_API_KEY=sk-xxx ai-agent-java
# ============================================

# ---- 第1阶段：Maven 编译 ----
FROM maven:3.9-eclipse-temurin-22 AS builder

WORKDIR /build
COPY pom.xml .
# 先下载依赖（利用 Docker 缓存）
RUN mvn dependency:go-offline -Pspring -q || true
COPY src/ src/
RUN mvn package -Pspring -DskipTests -q

# ---- 第2阶段：运行（用 JRE slim 镜像减小体积）----
FROM eclipse-temurin:22-jre-alpine

WORKDIR /app
COPY --from=builder /build/target/*.jar app.jar

EXPOSE 8080

# Spring Boot 启动
CMD ["java", "-jar", "app.jar"]
