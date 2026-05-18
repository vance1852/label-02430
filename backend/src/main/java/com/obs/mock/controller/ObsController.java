package com.obs.mock.controller;

import com.obs.mock.model.ListObjectsResponse;
import com.obs.mock.model.ObjectMetadata;
import com.obs.mock.service.ObsService;
import com.obs.mock.util.ContentTypeUtils;
import com.obs.mock.util.FileUtils;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.StreamingOutput;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.InputStream;

/**
 * OBS REST API 控制器
 * 实现华为云 OBS 风格的 RESTful 接口
 */
@Path("/")
public class ObsController {
    
    private static final Logger logger = LoggerFactory.getLogger(ObsController.class);
    
    private final ObsService obsService;
    
    public ObsController(ObsService obsService) {
        this.obsService = obsService;
    }
    
    /**
     * 上传文件
     * PUT /{bucket}/{objectKey}
     *
     * @param bucket      桶名称
     * @param objectKey   对象键（支持多级路径）
     * @param inputStream 文件流
     * @param contentLength 内容长度
     * @return 200 OK
     */
    @PUT
    @Path("/{bucket}/{objectKey:.*}")
    @Consumes(MediaType.WILDCARD)
    @Produces(MediaType.APPLICATION_JSON)
    public Response putObject(
            @PathParam("bucket") String bucket,
            @PathParam("objectKey") String objectKey,
            InputStream inputStream,
            @HeaderParam("Content-Length") long contentLength) {
        
        logger.debug("PUT /{}/{}, Content-Length: {}", bucket, objectKey, contentLength);
        
        // 规范化 objectKey
        String normalizedKey = FileUtils.normalizeObjectKey(objectKey);
        
        ObjectMetadata metadata = obsService.putObject(
                bucket, normalizedKey, inputStream, contentLength);
        
        // 构建成功响应体，让 curl 调用能看到结果
        java.util.Map<String, Object> responseBody = new java.util.LinkedHashMap<>();
        responseBody.put("status", "success");
        responseBody.put("bucket", bucket);
        responseBody.put("key", normalizedKey);
        responseBody.put("etag", metadata.getEtag());
        responseBody.put("size", metadata.getSize());
        responseBody.put("contentType", metadata.getContentType());
        
        return Response.ok(responseBody)
                .header("ETag", "\"" + metadata.getEtag() + "\"")
                .header("x-obs-request-id", generateRequestId())
                .type(MediaType.APPLICATION_JSON)
                .build();
    }
    
    /**
     * 下载文件
     * GET /{bucket}/{objectKey}
     *
     * @param bucket    桶名称
     * @param objectKey 对象键
     * @return 文件流
     */
    @GET
    @Path("/{bucket}/{objectKey:.*}")
    @Produces(MediaType.WILDCARD)
    public Response getObject(
            @PathParam("bucket") String bucket,
            @PathParam("objectKey") String objectKey) {
        
        logger.debug("GET /{}/{}", bucket, objectKey);
        
        // 规范化 objectKey
        String normalizedKey = FileUtils.normalizeObjectKey(objectKey);
        
        // 获取元数据
        ObjectMetadata metadata = obsService.getObjectMetadata(bucket, normalizedKey);
        
        // 获取文件流
        InputStream inputStream = obsService.getObject(bucket, normalizedKey);
        
        // 构建流式响应
        StreamingOutput streamingOutput = output -> {
            try (InputStream is = inputStream) {
                byte[] buffer = new byte[8192];
                int bytesRead;
                while ((bytesRead = is.read(buffer)) != -1) {
                    output.write(buffer, 0, bytesRead);
                }
                output.flush();
            }
        };
        
        // 获取文件名（用于 Content-Disposition）
        String filename = normalizedKey;
        int lastSlash = filename.lastIndexOf('/');
        if (lastSlash >= 0) {
            filename = filename.substring(lastSlash + 1);
        }
        
        return Response.ok(streamingOutput)
                .header("Content-Type", metadata.getContentType())
                .header("Content-Length", metadata.getSize())
                .header("Content-Disposition", "attachment; filename=\"" + filename + "\"")
                .header("ETag", "\"" + metadata.getEtag() + "\"")
                .header("Last-Modified", metadata.getLastModified().toString())
                .header("x-obs-request-id", generateRequestId())
                .build();
    }
    
    /**
     * 删除文件
     * DELETE /{bucket}/{objectKey}
     *
     * @param bucket    桶名称
     * @param objectKey 对象键
     * @return 204 No Content
     */
    @DELETE
    @Path("/{bucket}/{objectKey:.*}")
    public Response deleteObject(
            @PathParam("bucket") String bucket,
            @PathParam("objectKey") String objectKey) {
        
        logger.debug("DELETE /{}/{}", bucket, objectKey);
        
        // 规范化 objectKey
        String normalizedKey = FileUtils.normalizeObjectKey(objectKey);
        
        obsService.deleteObject(bucket, normalizedKey);
        
        // 构建成功响应体，让 curl 调用能看到结果
        java.util.Map<String, Object> responseBody = new java.util.LinkedHashMap<>();
        responseBody.put("status", "success");
        responseBody.put("message", "Object deleted successfully");
        responseBody.put("bucket", bucket);
        responseBody.put("key", normalizedKey);
        
        return Response.status(200)
                .entity(responseBody)
                .header("x-obs-request-id", generateRequestId())
                .type(MediaType.APPLICATION_JSON)
                .build();
    }
    
    /**
     * 列出文件
     * GET /{bucket}?prefix=xxx&limit=100&offset=0
     *
     * @param bucket 桶名称
     * @param prefix 前缀过滤（可选）
     * @param limit  返回数量限制（可选）
     * @param offset 偏移量（可选）
     * @return 文件列表 JSON
     */
    @GET
    @Path("/{bucket}")
    @Produces(MediaType.APPLICATION_JSON)
    public Response listObjects(
            @PathParam("bucket") String bucket,
            @QueryParam("prefix") String prefix,
            @QueryParam("limit") Integer limit,
            @QueryParam("offset") Integer offset) {
        
        logger.debug("GET /{} prefix={}, limit={}, offset={}", 
                bucket, prefix, limit, offset);
        
        ListObjectsResponse response = obsService.listObjects(bucket, prefix, limit, offset);
        
        return Response.ok(response)
                .header("x-obs-request-id", generateRequestId())
                .build();
    }
    
    /**
     * HEAD 请求 - 获取对象元数据
     * HEAD /{bucket}/{objectKey}
     */
    @HEAD
    @Path("/{bucket}/{objectKey:.*}")
    public Response headObject(
            @PathParam("bucket") String bucket,
            @PathParam("objectKey") String objectKey) {
        
        logger.debug("HEAD /{}/{}", bucket, objectKey);
        
        String normalizedKey = FileUtils.normalizeObjectKey(objectKey);
        ObjectMetadata metadata = obsService.getObjectMetadata(bucket, normalizedKey);
        
        return Response.ok()
                .header("Content-Type", metadata.getContentType())
                .header("Content-Length", metadata.getSize())
                .header("ETag", "\"" + metadata.getEtag() + "\"")
                .header("Last-Modified", metadata.getLastModified().toString())
                .header("x-obs-request-id", generateRequestId())
                .build();
    }
    
    /**
     * 生成请求 ID
     */
    private String generateRequestId() {
        return "REQ-" + System.currentTimeMillis() + "-" + 
               String.format("%04d", (int)(Math.random() * 10000));
    }
}
