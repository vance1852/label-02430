# OBS Mock Service - 项目设计文档

## 1. 系统架构

```mermaid
flowchart TD
    subgraph Client["客户端"]
        A[HTTP Client / curl / SDK]
    end
    
    subgraph Server["Jetty Server :8080"]
        B[CXF JAX-RS Endpoint]
        C[ExceptionMapper]
        D[LoggingFilter]
    end
    
    subgraph Application["应用层"]
        E[ObsController]
        F[ObsService]
        G[StorageService]
    end
    
    subgraph Storage["存储层"]
        H[Local FileSystem]
        I[/data/buckets/]
    end
    
    A -->|REST API| B
    B --> C
    B --> D
    D --> E
    E --> F
    F --> G
    G --> H
    H --> I
```

## 2. 目录结构

```
backend/
├── src/main/java/com/obs/mock/
│   ├── Application.java              # 主启动类
│   ├── config/
│   │   └── JettyServer.java          # Jetty 配置
│   ├── controller/
│   │   └── ObsController.java        # REST 接口
│   ├── service/
│   │   ├── ObsService.java           # 业务逻辑
│   │   └── StorageService.java       # 存储操作
│   ├── model/
│   │   ├── ObjectMetadata.java       # 文件元数据
│   │   ├── ListObjectsResponse.java  # 列表响应
│   │   └── ErrorResponse.java        # 错误响应
│   ├── exception/
│   │   ├── ObsException.java         # 自定义异常
│   │   └── ObsExceptionMapper.java   # 异常映射器
│   ├── filter/
│   │   └── LoggingFilter.java        # 日志过滤器
│   └── util/
│       ├── FileUtils.java            # 文件工具
│       └── ContentTypeUtils.java     # MIME 类型工具
├── src/main/resources/
│   └── logback.xml                   # 日志配置
├── src/test/java/
│   └── com/obs/mock/
│       └── ObsControllerTest.java    # 单元测试
├── pom.xml
└── Dockerfile
```

## 3. 接口清单

### ObsController

| 接口 | 方法 | 路径 | 描述 |
|------|------|------|------|
| 上传文件 | PUT | `/{bucket}/{objectKey:.*}` | 上传文件到指定桶 |
| 下载文件 | GET | `/{bucket}/{objectKey:.*}` | 下载指定文件 |
| 删除文件 | DELETE | `/{bucket}/{objectKey:.*}` | 删除指定文件 |
| 列出文件 | GET | `/{bucket}` | 列出桶内文件 |

## 4. 错误码定义

| Code | HTTP Status | Message |
|------|-------------|---------|
| NoSuchBucket | 404 | The specified bucket does not exist |
| NoSuchKey | 404 | The specified key does not exist |
| InvalidArgument | 400 | Invalid argument |
| EntityTooLarge | 400 | Your proposed upload exceeds the maximum allowed size |
| InternalError | 500 | We encountered an internal error |

## 5. 存储结构

```
/data/
└── buckets/
    ├── bucket1/
    │   ├── file1.txt
    │   └── folder/
    │       └── file2.jpg
    └── bucket2/
        └── document.pdf
```
