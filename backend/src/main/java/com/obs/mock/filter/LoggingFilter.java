package com.obs.mock.filter;

import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.container.ContainerResponseContext;
import jakarta.ws.rs.container.ContainerResponseFilter;
import jakarta.ws.rs.ext.Provider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;

/**
 * 请求/响应日志过滤器
 * 记录所有 API 调用的详细信息
 */
@Provider
public class LoggingFilter implements ContainerRequestFilter, ContainerResponseFilter {
    
    private static final Logger logger = LoggerFactory.getLogger(LoggingFilter.class);
    private static final String START_TIME = "request-start-time";
    private static final String REQUEST_ID = "request-id";
    
    @Override
    public void filter(ContainerRequestContext requestContext) throws IOException {
        // 记录请求开始时间
        requestContext.setProperty(START_TIME, System.currentTimeMillis());
        
        // 生成请求 ID
        String requestId = generateRequestId();
        requestContext.setProperty(REQUEST_ID, requestId);
        
        // 记录请求日志
        logger.info("[{}] --> {} {} | Content-Length: {} | Content-Type: {}",
                requestId,
                requestContext.getMethod(),
                requestContext.getUriInfo().getRequestUri(),
                requestContext.getLength(),
                requestContext.getMediaType()
        );
    }
    
    @Override
    public void filter(ContainerRequestContext requestContext, 
                       ContainerResponseContext responseContext) throws IOException {
        // 计算请求耗时
        Long startTime = (Long) requestContext.getProperty(START_TIME);
        long duration = startTime != null ? System.currentTimeMillis() - startTime : 0;
        
        String requestId = (String) requestContext.getProperty(REQUEST_ID);
        
        // 记录响应日志
        logger.info("[{}] <-- {} {} | Status: {} | Duration: {}ms | Content-Length: {}",
                requestId,
                requestContext.getMethod(),
                requestContext.getUriInfo().getRequestUri(),
                responseContext.getStatus(),
                duration,
                responseContext.getLength()
        );
        
        // 添加响应头
        responseContext.getHeaders().add("X-Request-Id", requestId);
        responseContext.getHeaders().add("X-Response-Time", duration + "ms");
    }
    
    private String generateRequestId() {
        return "REQ-" + System.currentTimeMillis() + "-" + 
               String.format("%04d", (int)(Math.random() * 10000));
    }
}
