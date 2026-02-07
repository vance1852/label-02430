# OBS Mock Service

模拟华为云 OBS 的文件上传下载 Web 服务，基于 Jetty + CXF 实现。

---

## How to Run

### 方式一：Docker Compose（推荐）

```bash
# 构建并启动服务
docker-compose up --build -d

# 查看日志
docker-compose logs -f obs-mock

# 停止服务
docker-compose down
```

### 方式二：本地运行

```bash
# 进入后端目录
cd backend

# 编译打包
mvn clean package -DskipTests

# 运行
java -jar target/obs-mock-service-1.0.0.jar

# 或指定端口和存储路径
java -jar target/obs-mock-service-1.0.0.jar --port 8080 --storage ./data/buckets
```

### 方式三：Maven 直接运行

```bash
cd backend
mvn clean compile exec:java -Dexec.mainClass="com.obs.mock.Application"
```

---

## Services

| 服务 | 端口 | 说明 |
|------|------|------|
| OBS Mock Service | 8081 (Docker) / 8080 (本地) | 模拟 OBS REST API |

### API 端点

- 基础 URL: `http://localhost:8081/obs`

| 接口 | 方法 | 路径 | 说明 |
|------|------|------|------|
| 上传文件 | PUT | `/{bucket}/{objectKey}` | 上传文件到指定桶 |
| 下载文件 | GET | `/{bucket}/{objectKey}` | 下载指定文件 |
| 删除文件 | DELETE | `/{bucket}/{objectKey}` | 删除指定文件 |
| 列出文件 | GET | `/{bucket}` | 列出桶内文件 |
| 获取元数据 | HEAD | `/{bucket}/{objectKey}` | 获取文件元数据 |

---

## 测试账号

本服务无需认证，直接调用 API 即可。

---

## 题目内容

请基于 Jetty + CXF 开发模拟华为云 OBS 的文件上传下载 Web 服务，具体要求如下：

### 1. 技术架构
- Jetty：嵌入式启动，配置端口（默认 8080）、线程池、上下文路径
- CXF：实现 JAX-RS 规范的 RESTful 接口，支持 JSON/二进制流响应
- 存储层：本地文件系统（bucket 目录自动创建，文件按 objectKey 层级存储）

### 2. 接口规范（严格对齐华为云 OBS REST API 风格）

| 接口 | 请求方法 | 路径 | 请求参数 | 响应格式/状态码 |
|------|----------|------|----------|-----------------|
| 上传文件 | PUT | /{bucket}/{objectKey} | 请求体=文件流 | 200 OK（成功）/400（参数错误）/500（服务异常） |
| 下载文件 | GET | /{bucket}/{objectKey} | - | 200（返回文件流）/404（文件不存在） |
| 删除文件 | DELETE | /{bucket}/{objectKey} | - | 204 No Content（成功）/404（文件不存在） |
| 列出文件 | GET | /{bucket} | prefix（可选，前缀过滤） | 200（JSON 数组返回 objectKey 列表）/404（桶不存在） |

### 3. 功能增强
- 上传：支持大文件流上传（分片暂不支持）、覆盖已有文件、校验文件大小（最大 100MB）
- 下载：设置响应头（Content-Disposition、Content-Length、Content-Type）
- 列表：支持按前缀过滤、分页（limit/offset 参数）、返回文件元数据（大小、修改时间）
- 异常处理：统一异常拦截器，返回 OBS 风格的错误响应

### 4. 工程化要求
- 代码结构：遵循分层设计（Controller/Service/Storage/Util）
- 依赖管理：提供 Maven pom.xml
- 日志：集成 SLF4J + Logback
- 测试：提供 JUnit 测试用例

---

## 接口测试文档

### 1. 上传文件

```bash
# 上传文本文件
curl -X PUT "http://localhost:8081/obs/my-bucket/hello.txt" \
  -H "Content-Type: text/plain" \
  -d "Hello, OBS Mock Service!"

# 上传二进制文件
curl -X PUT "http://localhost:8081/obs/my-bucket/images/photo.jpg" \
  -H "Content-Type: image/jpeg" \
  --data-binary @/path/to/photo.jpg

# 上传到多级目录
curl -X PUT "http://localhost:8081/obs/my-bucket/folder1/folder2/document.pdf" \
  -H "Content-Type: application/pdf" \
  --data-binary @/path/to/document.pdf
```

### 2. 下载文件

```bash
# 下载文件
curl -X GET "http://localhost:8081/obs/my-bucket/hello.txt" -o hello.txt

# 下载并查看响应头
curl -X GET "http://localhost:8081/obs/my-bucket/hello.txt" -I

# 下载多级目录文件
curl -X GET "http://localhost:8081/obs/my-bucket/folder1/folder2/document.pdf" -o document.pdf
```

### 3. 删除文件

```bash
# 删除文件
curl -X DELETE "http://localhost:8081/obs/my-bucket/hello.txt" -v

# 删除多级目录文件
curl -X DELETE "http://localhost:8081/obs/my-bucket/folder1/folder2/document.pdf" -v
```

### 4. 列出文件

```bash
# 列出桶内所有文件
curl -X GET "http://localhost:8081/obs/my-bucket"

# 按前缀过滤
curl -X GET "http://localhost:8081/obs/my-bucket?prefix=folder1/"

# 分页查询
curl -X GET "http://localhost:8081/obs/my-bucket?limit=10&offset=0"

# 组合查询
curl -X GET "http://localhost:8081/obs/my-bucket?prefix=images/&limit=20&offset=0"
```

### 5. 获取文件元数据

```bash
# HEAD 请求获取元数据
curl -X HEAD "http://localhost:8081/obs/my-bucket/hello.txt" -I
```

### 6. 错误响应示例

```bash
# 文件不存在
curl -X GET "http://localhost:8081/obs/my-bucket/non-existent.txt"
# 响应: {"Code":"NoSuchKey","Message":"The specified key does not exist","RequestId":"REQ-xxx","HostId":"obs-mock-service"}

# 桶不存在
curl -X GET "http://localhost:8081/obs/non-existent-bucket"
# 响应: {"Code":"NoSuchBucket","Message":"The specified bucket does not exist","RequestId":"REQ-xxx","HostId":"obs-mock-service"}

# 无效的桶名称
curl -X PUT "http://localhost:8081/obs/AB/test.txt" -d "test"
# 响应: {"Code":"InvalidBucketName","Message":"Bucket name must be 3-63 characters...","RequestId":"REQ-xxx","HostId":"obs-mock-service"}
```

---

## 测试说明

### 测试框架

- JUnit 5 (Jupiter)
- CXF JAX-RS Client
- Jackson ObjectMapper (含 JavaTimeModule)

### 运行测试

```bash
# 方式一：Docker 运行测试（推荐）
docker run --rm -v "${PWD}/backend:/app" -w /app maven:3.9-eclipse-temurin-17 mvn test

# 方式二：本地 Maven 运行
cd backend
mvn test
```

### 测试用例列表

| 序号 | 测试名称 | 描述 | 验证点 |
|------|----------|------|--------|
| 1 | 上传文件 - 正常场景 | PUT 上传文本文件 | 状态码 200，返回 ETag 和 x-obs-request-id |
| 2 | 上传文件 - 多级路径 | PUT 上传到嵌套目录 | 自动创建多级目录，状态码 200 |
| 3 | 下载文件 - 正常场景 | GET 下载已上传文件 | 状态码 200，Content-Type/Length/Disposition 正确 |
| 4 | 下载文件 - 文件不存在 | GET 不存在的文件 | 状态码 404，返回 NoSuchKey 错误 |
| 5 | 列出文件 - 正常场景 | GET 列出桶内文件 | 状态码 200，返回文件列表含元数据 |
| 6 | 列出文件 - 前缀过滤 | GET 带 prefix 参数 | 仅返回匹配前缀的文件 |
| 7 | 列出文件 - 分页 | GET 带 limit/offset | 返回指定数量，truncated=true |
| 8 | 列出文件 - 桶不存在 | GET 不存在的桶 | 状态码 404，返回 NoSuchBucket 错误 |
| 9 | HEAD 请求 - 获取元数据 | HEAD 获取文件信息 | 状态码 200，返回 Content-Type/Length/ETag/Last-Modified |
| 10 | 删除文件 - 正常场景 | DELETE 删除文件 | 状态码 204，再次 GET 返回 404 |
| 11 | 删除文件 - 文件不存在 | DELETE 不存在的文件 | 状态码 404，返回 NoSuchKey 错误 |
| 12 | 上传文件 - 无效桶名称 | PUT 到非法桶名 | 状态码 400，返回 InvalidBucketName 错误 |
| 13 | 上传文件 - 覆盖已有文件 | PUT 覆盖同名文件 | 状态码 200，内容已更新 |

### 测试覆盖场景

- ✅ 正常上传/下载/删除/列表操作
- ✅ 多级目录路径支持
- ✅ 前缀过滤和分页查询
- ✅ 文件覆盖更新
- ✅ 文件不存在异常 (NoSuchKey)
- ✅ 桶不存在异常 (NoSuchBucket)
- ✅ 无效桶名称校验 (InvalidBucketName)
- ✅ HEAD 请求获取元数据
- ✅ 响应头验证 (ETag, Content-Type, Content-Length, Content-Disposition)

---

## 项目结构

```
.
├── backend/                          # 后端服务
│   ├── src/main/java/com/obs/mock/
│   │   ├── Application.java          # 主启动类
│   │   ├── config/
│   │   │   └── JettyServer.java      # Jetty 配置
│   │   ├── controller/
│   │   │   └── ObsController.java    # REST 接口
│   │   ├── service/
│   │   │   ├── ObsService.java       # 业务逻辑
│   │   │   └── StorageService.java   # 存储操作
│   │   ├── model/
│   │   │   ├── ObjectMetadata.java   # 文件元数据
│   │   │   ├── ListObjectsResponse.java
│   │   │   └── ErrorResponse.java    # 错误响应
│   │   ├── exception/
│   │   │   ├── ObsException.java     # 自定义异常
│   │   │   └── ObsExceptionMapper.java
│   │   ├── filter/
│   │   │   └── LoggingFilter.java    # 日志过滤器
│   │   └── util/
│   │       ├── FileUtils.java
│   │       └── ContentTypeUtils.java
│   ├── src/main/resources/
│   │   └── logback.xml               # 日志配置
│   ├── src/test/java/
│   │   └── com/obs/mock/
│   │       └── ObsControllerTest.java
│   ├── pom.xml
│   └── Dockerfile
├── docs/
│   └── project_design.md             # 设计文档
├── docker-compose.yml
├── .gitignore
└── README.md
```

---

## 设计说明

### 列表接口响应格式

需求表格中要求列表接口返回"JSON 数组返回 objectKey 列表"，但实际实现返回的是包装对象：

```json
{
  "bucket": "my-bucket",
  "prefix": "folder1/",
  "maxKeys": 1000,
  "isTruncated": false,
  "contents": [
    {
      "key": "folder1/file.txt",
      "size": 1024,
      "lastModified": "2026-02-07T10:00:00",
      "contentType": "text/plain",
      "etag": "d41d8cd98f00b204e9800998ecf8427e"
    }
  ],
  "totalCount": 1,
  "offset": 0
}
```

这是有意为之的设计选择，原因如下：

1. 需求第3点"功能增强"明确要求支持分页（limit/offset）和返回文件元数据（大小、修改时间），纯 JSON 数组无法承载这些信息
2. 华为云 OBS 真实 API 返回的也是结构化对象（包含 `Contents`、`IsTruncated`、`NextMarker` 等字段），而非简单数组
3. `isTruncated` 字段对于分页场景至关重要，客户端需要知道是否还有更多数据

### 文件大小校验

实现了双重校验机制防止恶意上传：

1. Content-Length 初步校验：快速拒绝声明超过 100MB 的请求
2. 流式字节计数校验：在实际读取流时计数，超过限制立即中断并删除已写入的部分文件

这可以防止客户端伪造较小的 Content-Length 但发送超大文件流的攻击。

---

## 技术栈

- Java 17
- Jetty 11 (嵌入式)
- Apache CXF 4.0 (JAX-RS)
- Jackson (JSON 序列化)
- SLF4J + Logback (日志)
- JUnit 5 (测试)
- Maven (构建)
- Docker (容器化)
