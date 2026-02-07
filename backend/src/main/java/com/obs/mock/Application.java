package com.obs.mock;

import com.obs.mock.config.JettyServer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * OBS Mock Service 主启动类
 * 模拟华为云 OBS REST API 的文件上传下载服务
 */
public class Application {
    
    private static final Logger logger = LoggerFactory.getLogger(Application.class);
    
    public static void main(String[] args) {
        int port = getPort(args);
        String storagePath = getStoragePath(args);
        
        logger.info("========================================");
        logger.info("  OBS Mock Service Starting...");
        logger.info("  Port: {}", port);
        logger.info("  Storage Path: {}", storagePath);
        logger.info("========================================");
        
        try {
            JettyServer server = new JettyServer(port, storagePath);
            server.start();
            
            logger.info("========================================");
            logger.info("  OBS Mock Service Started Successfully");
            logger.info("  API Endpoint: http://localhost:{}/obs", port);
            logger.info("========================================");
            
            // 添加关闭钩子
            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                logger.info("Shutting down OBS Mock Service...");
                try {
                    server.stop();
                } catch (Exception e) {
                    logger.error("Error during shutdown", e);
                }
            }));
            
            server.join();
        } catch (Exception e) {
            logger.error("Failed to start OBS Mock Service", e);
            System.exit(1);
        }
    }
    
    private static int getPort(String[] args) {
        // 优先从环境变量获取
        String envPort = System.getenv("OBS_PORT");
        if (envPort != null && !envPort.isEmpty()) {
            try {
                return Integer.parseInt(envPort);
            } catch (NumberFormatException e) {
                logger.warn("Invalid OBS_PORT environment variable: {}", envPort);
            }
        }
        
        // 从命令行参数获取
        for (int i = 0; i < args.length - 1; i++) {
            if ("--port".equals(args[i]) || "-p".equals(args[i])) {
                try {
                    return Integer.parseInt(args[i + 1]);
                } catch (NumberFormatException e) {
                    logger.warn("Invalid port argument: {}", args[i + 1]);
                }
            }
        }
        
        return 8080; // 默认端口
    }
    
    private static String getStoragePath(String[] args) {
        // 优先从环境变量获取
        String envPath = System.getenv("OBS_STORAGE_PATH");
        if (envPath != null && !envPath.isEmpty()) {
            return envPath;
        }
        
        // 从命令行参数获取
        for (int i = 0; i < args.length - 1; i++) {
            if ("--storage".equals(args[i]) || "-s".equals(args[i])) {
                return args[i + 1];
            }
        }
        
        return "./data/buckets"; // 默认存储路径
    }
}
