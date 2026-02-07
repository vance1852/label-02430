package com.obs.mock.service;

import com.obs.mock.exception.ObsException;
import com.obs.mock.model.ListObjectsResponse;
import com.obs.mock.model.ObjectMetadata;
import com.obs.mock.util.FileUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.InputStream;
import java.util.List;

/**
 * OBS 业务服务层
 * 处理业务逻辑和参数校验
 */
public class ObsService {
    
    private static final Logger logger = LoggerFactory.getLogger(ObsService.class);
    
    // 默认分页大小
    private static final int DEFAULT_LIMIT = 1000;
    
    private final StorageService storageService;
    
    public ObsService(StorageService storageService) {
        this.storageService = storageService;
    }
    
    /**
     * 上传对象
     *
     * @param bucket      桶名称
     * @param objectKey   对象键
     * @param inputStream 文件输入流
     * @param contentLength 内容长度
     * @return 对象元数据
     */
    public ObjectMetadata putObject(String bucket, String objectKey, 
                                     InputStream inputStream, long contentLength) {
        // 参数校验
        validateBucketName(bucket);
        validateObjectKey(objectKey);
        
        // 文件大小校验（基于 Content-Length 的初步校验）
        if (contentLength > StorageService.MAX_FILE_SIZE) {
            logger.warn("File too large: {} bytes, max allowed: {} bytes", 
                    contentLength, StorageService.MAX_FILE_SIZE);
            throw new ObsException(ObsException.ErrorCode.ENTITY_TOO_LARGE,
                    String.format("Your proposed upload of %s exceeds the maximum allowed size of %s",
                            FileUtils.formatSize(contentLength), 
                            FileUtils.formatSize(StorageService.MAX_FILE_SIZE)));
        }
        
        logger.info("Uploading object: {}/{}, size: {}", 
                bucket, objectKey, FileUtils.formatSize(contentLength));
        
        // 保存对象
        ObjectMetadata metadata = storageService.saveObject(bucket, objectKey, inputStream);
        
        logger.info("Object uploaded successfully: {}/{}, etag: {}", 
                bucket, objectKey, metadata.getEtag());
        
        return metadata;
    }
    
    /**
     * 下载对象
     *
     * @param bucket    桶名称
     * @param objectKey 对象键
     * @return 文件输入流
     */
    public InputStream getObject(String bucket, String objectKey) {
        // 参数校验
        validateBucketName(bucket);
        validateObjectKey(objectKey);
        
        logger.info("Downloading object: {}/{}", bucket, objectKey);
        
        return storageService.readObject(bucket, objectKey);
    }
    
    /**
     * 获取对象元数据
     *
     * @param bucket    桶名称
     * @param objectKey 对象键
     * @return 对象元数据
     */
    public ObjectMetadata getObjectMetadata(String bucket, String objectKey) {
        validateBucketName(bucket);
        validateObjectKey(objectKey);
        
        return storageService.getObjectMetadata(bucket, objectKey);
    }
    
    /**
     * 删除对象
     *
     * @param bucket    桶名称
     * @param objectKey 对象键
     */
    public void deleteObject(String bucket, String objectKey) {
        // 参数校验
        validateBucketName(bucket);
        validateObjectKey(objectKey);
        
        logger.info("Deleting object: {}/{}", bucket, objectKey);
        
        storageService.deleteObject(bucket, objectKey);
        
        logger.info("Object deleted successfully: {}/{}", bucket, objectKey);
    }
    
    /**
     * 列出对象
     *
     * @param bucket 桶名称
     * @param prefix 前缀过滤
     * @param limit  返回数量限制
     * @param offset 偏移量
     * @return 对象列表响应
     */
    public ListObjectsResponse listObjects(String bucket, String prefix, 
                                            Integer limit, Integer offset) {
        // 参数校验
        validateBucketName(bucket);
        
        // 处理分页参数
        int actualLimit = (limit != null && limit > 0) ? Math.min(limit, DEFAULT_LIMIT) : DEFAULT_LIMIT;
        int actualOffset = (offset != null && offset >= 0) ? offset : 0;
        
        logger.info("Listing objects in bucket: {}, prefix: {}, limit: {}, offset: {}", 
                bucket, prefix, actualLimit, actualOffset);
        
        // 获取对象列表
        List<ObjectMetadata> objects = storageService.listObjects(
                bucket, prefix, actualLimit, actualOffset);
        
        // 统计总数
        int totalCount = storageService.countObjects(bucket, prefix);
        
        // 判断是否还有更多数据
        boolean isTruncated = (actualOffset + objects.size()) < totalCount;
        
        ListObjectsResponse response = new ListObjectsResponse(
                bucket,
                prefix,
                actualLimit,
                isTruncated,
                objects,
                totalCount,
                actualOffset
        );
        
        logger.info("Listed {} objects in bucket: {}, total: {}", 
                objects.size(), bucket, totalCount);
        
        return response;
    }
    
    /**
     * 检查对象是否存在
     *
     * @param bucket    桶名称
     * @param objectKey 对象键
     * @return 是否存在
     */
    public boolean objectExists(String bucket, String objectKey) {
        return storageService.objectExists(bucket, objectKey);
    }
    
    /**
     * 校验桶名称
     */
    private void validateBucketName(String bucket) {
        if (bucket == null || bucket.isEmpty()) {
            throw new ObsException(ObsException.ErrorCode.INVALID_BUCKET_NAME,
                    "Bucket name cannot be empty");
        }
        
        if (!FileUtils.isValidBucketName(bucket)) {
            throw new ObsException(ObsException.ErrorCode.INVALID_BUCKET_NAME,
                    "Bucket name must be 3-63 characters long and can only contain " +
                    "lowercase letters, numbers, and hyphens");
        }
    }
    
    /**
     * 校验对象键
     */
    private void validateObjectKey(String objectKey) {
        if (objectKey == null || objectKey.isEmpty()) {
            throw new ObsException(ObsException.ErrorCode.INVALID_OBJECT_KEY,
                    "Object key cannot be empty");
        }
        
        String normalizedKey = FileUtils.normalizeObjectKey(objectKey);
        if (!FileUtils.isValidObjectKey(normalizedKey)) {
            throw new ObsException(ObsException.ErrorCode.INVALID_OBJECT_KEY,
                    "Object key is not valid");
        }
    }
}
