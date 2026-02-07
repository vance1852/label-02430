# 多阶段构建 - 支持 ARM64 和 AMD64
FROM --platform=$BUILDPLATFORM maven:3.9-eclipse-temurin-17 AS builder

WORKDIR /app

# 复制 pom.xml 并下载依赖（利用 Docker 缓存）
COPY pom.xml .
RUN mvn dependency:go-offline -B

# 复制源代码并构建
COPY src ./src
RUN mvn clean package -DskipTests -B

# 运行阶段 - 使用跨平台基础镜像
FROM eclipse-temurin:17-jre

LABEL maintainer="OBS Mock Service"
LABEL description="Mock implementation of Huawei Cloud OBS REST API"

WORKDIR /app

# 创建非 root 用户
RUN groupadd -r obs && useradd -r -g obs obs

# 创建数据目录
RUN mkdir -p /data/buckets /app/logs && \
    chown -R obs:obs /data /app

# 从构建阶段复制 JAR 文件
COPY --from=builder /app/target/obs-mock-service-1.0.0.jar /app/obs-mock-service.jar

# 切换到非 root 用户
USER obs

# 环境变量
ENV OBS_PORT=8080
ENV OBS_STORAGE_PATH=/data/buckets
ENV JAVA_OPTS="-Xms256m -Xmx512m"

# 暴露端口
EXPOSE 8080

# 健康检查
HEALTHCHECK --interval=30s --timeout=10s --start-period=10s --retries=3 \
    CMD curl -f http://localhost:8080/obs/health-check 2>/dev/null || \
        wget -q -O /dev/null http://localhost:8080/obs/health-check 2>/dev/null || exit 1

# 启动命令
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar /app/obs-mock-service.jar"]
