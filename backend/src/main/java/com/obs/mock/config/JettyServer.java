package com.obs.mock.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.fasterxml.jackson.jakarta.rs.json.JacksonJsonProvider;
import com.obs.mock.controller.ObsController;
import com.obs.mock.exception.ObsExceptionMapper;
import com.obs.mock.filter.LoggingFilter;
import com.obs.mock.service.ObsService;
import com.obs.mock.service.StorageService;
import org.apache.cxf.jaxrs.JAXRSServerFactoryBean;
import org.apache.cxf.jaxrs.lifecycle.SingletonResourceProvider;
import org.eclipse.jetty.server.Server;
import org.eclipse.jetty.util.thread.QueuedThreadPool;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Arrays;

/**
 * Jetty 服务器配置类
 * 配置嵌入式 Jetty 服务器和 CXF JAX-RS 端点
 */
public class JettyServer {
    
    private static final Logger logger = LoggerFactory.getLogger(JettyServer.class);
    
    private final int port;
    private final String storagePath;
    private Server server;
    private org.apache.cxf.endpoint.Server cxfServer;
    
    // 线程池配置
    private static final int MIN_THREADS = 10;
    private static final int MAX_THREADS = 200;
    private static final int IDLE_TIMEOUT = 60000;
    
    public JettyServer(int port, String storagePath) {
        this.port = port;
        this.storagePath = storagePath;
    }
    
    public void start() throws Exception {
        // 配置线程池
        QueuedThreadPool threadPool = new QueuedThreadPool();
        threadPool.setMinThreads(MIN_THREADS);
        threadPool.setMaxThreads(MAX_THREADS);
        threadPool.setIdleTimeout(IDLE_TIMEOUT);
        threadPool.setName("obs-jetty");
        
        logger.info("Configuring Jetty thread pool: min={}, max={}, idleTimeout={}ms",
                MIN_THREADS, MAX_THREADS, IDLE_TIMEOUT);
        
        // 初始化服务层
        StorageService storageService = new StorageService(storagePath);
        ObsService obsService = new ObsService(storageService);
        ObsController obsController = new ObsController(obsService);
        
        // 配置 Jackson JSON Provider
        ObjectMapper objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());
        objectMapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        JacksonJsonProvider jsonProvider = new JacksonJsonProvider(objectMapper);
        
        // 配置 CXF JAX-RS
        JAXRSServerFactoryBean factory = new JAXRSServerFactoryBean();
        factory.setResourceClasses(ObsController.class);
        factory.setResourceProvider(ObsController.class, 
                new SingletonResourceProvider(obsController));
        factory.setAddress("http://0.0.0.0:" + port + "/obs");
        factory.setProviders(Arrays.asList(
                jsonProvider,
                new ObsExceptionMapper(),
                new LoggingFilter()
        ));
        
        // 启动 CXF 服务器
        cxfServer = factory.create();
        
        logger.info("CXF JAX-RS server started at http://0.0.0.0:{}/obs", port);
    }
    
    public void stop() throws Exception {
        if (cxfServer != null) {
            cxfServer.stop();
            cxfServer.destroy();
            logger.info("CXF server stopped");
        }
        if (server != null) {
            server.stop();
            logger.info("Jetty server stopped");
        }
    }
    
    public void join() throws InterruptedException {
        // CXF 内置的 Jetty 会自动阻塞
        Thread.currentThread().join();
    }
}
