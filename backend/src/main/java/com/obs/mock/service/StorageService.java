package com.obs.mock.service;

import com.obs.mock.exception.ObsException;
import com.obs.mock.model.ObjectMetadata;
import com.obs.mock.util.ContentTypeUtils;
import com.obs.mock.util.FileUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/**
 * 存储服务层
 * 负责本地文件系统的读写操作
 */
public class StorageService {
    
    private static final Logger logger = LoggerFactory.getLogger(StorageService.class);
    
    // 最大文件大小：100MB
    public static final long MAX_FILE_SIZE = 100 * 1024 * 1024;
    
    private final Path basePath;
    
    public StorageService(String storagePath) {
        this.basePath = Paths.get(storagePath).toAbsolutePath().normalize();
        initializeStorage();
    }
    
    /**
     * 初始化存储目录
     */
    private void initializeStorage() {
        try {
            if (!Files.exists(basePath)) {
                Files.createDirectories(basePath);
                logger.info("Created storage directory: {}", basePath);
            }
        } catch (IOException e) {
            logger.error("Failed to create storage directory: {}", basePath, e);
            throw new ObsException(ObsException.ErrorCode.INTERNAL_ERROR, e);
        }
    }
    
    /**
     * 获取 bucket 路径
     */
    public Path getBucketPath(String bucket) {
        return basePath.resolve(bucket).normalize();
    }
    
    /**
     * 获取对象路径
     */
    public Path getObjectPath(String bucket, String objectKey) {
        return getBucketPath(bucket).resolve(objectKey).normalize();
    }
    
    /**
     * 检查 bucket 是否存在
     */
    public boolean bucketExists(String bucket) {
        Path bucketPath = getBucketPath(bucket);
        return Files.exists(bucketPath) && Files.isDirectory(bucketPath);
    }
    
    /**
     * 创建 bucket（如果不存在）
     */
    public void ensureBucketExists(String bucket) {
        Path bucketPath = getBucketPath(bucket);
        try {
            if (!Files.exists(bucketPath)) {
                Files.createDirectories(bucketPath);
                logger.info("Created bucket: {}", bucket);
            }
        } catch (IOException e) {
            logger.error("Failed to create bucket: {}", bucket, e);
            throw new ObsException(ObsException.ErrorCode.INTERNAL_ERROR, e);
        }
    }
    
    /**
     * 检查对象是否存在
     */
    public boolean objectExists(String bucket, String objectKey) {
        Path objectPath = getObjectPath(bucket, objectKey);
        return Files.exists(objectPath) && Files.isRegularFile(objectPath);
    }
    
    /**
     * 保存对象
     */
    public ObjectMetadata saveObject(String bucket, String objectKey, InputStream inputStream) {
        ensureBucketExists(bucket);
        
        Path objectPath = getObjectPath(bucket, objectKey);
        
        // 确保父目录存在
        try {
            Path parentDir = objectPath.getParent();
            if (parentDir != null && !Files.exists(parentDir)) {
                Files.createDirectories(parentDir);
            }
        } catch (IOException e) {
            logger.error("Failed to create parent directory for: {}/{}", bucket, objectKey, e);
            throw new ObsException(ObsException.ErrorCode.INTERNAL_ERROR, e);
        }
        
        // 写入文件（带大小限制，防止恶意客户端伪造 Content-Length）
        try (OutputStream outputStream = Files.newOutputStream(objectPath, 
                StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING)) {
            long size = FileUtils.copy(inputStream, outputStream, MAX_FILE_SIZE);
            logger.info("Saved object: {}/{}, size: {}", bucket, objectKey, FileUtils.formatSize(size));
            
            return getObjectMetadata(bucket, objectKey);
        } catch (FileUtils.FileSizeLimitException e) {
            // 超过大小限制，删除已写入的部分文件
            try {
                Files.deleteIfExists(objectPath);
            } catch (IOException ignored) {
            }
            logger.warn("File size limit exceeded for: {}/{}", bucket, objectKey);
            throw new ObsException(ObsException.ErrorCode.ENTITY_TOO_LARGE,
                    "Your proposed upload exceeds the maximum allowed size of " + 
                    FileUtils.formatSize(MAX_FILE_SIZE));
        } catch (IOException e) {
            logger.error("Failed to save object: {}/{}", bucket, objectKey, e);
            throw new ObsException(ObsException.ErrorCode.INTERNAL_ERROR, e);
        }
    }
    
    /**
     * 读取对象
     */
    public InputStream readObject(String bucket, String objectKey) {
        if (!bucketExists(bucket)) {
            throw new ObsException(ObsException.ErrorCode.NO_SUCH_BUCKET);
        }
        
        Path objectPath = getObjectPath(bucket, objectKey);
        
        if (!Files.exists(objectPath) || !Files.isRegularFile(objectPath)) {
            throw new ObsException(ObsException.ErrorCode.NO_SUCH_KEY);
        }
        
        try {
            return Files.newInputStream(objectPath);
        } catch (IOException e) {
            logger.error("Failed to read object: {}/{}", bucket, objectKey, e);
            throw new ObsException(ObsException.ErrorCode.INTERNAL_ERROR, e);
        }
    }
    
    /**
     * 删除对象
     */
    public void deleteObject(String bucket, String objectKey) {
        if (!bucketExists(bucket)) {
            throw new ObsException(ObsException.ErrorCode.NO_SUCH_BUCKET);
        }
        
        Path objectPath = getObjectPath(bucket, objectKey);
        
        if (!Files.exists(objectPath)) {
            throw new ObsException(ObsException.ErrorCode.NO_SUCH_KEY);
        }
        
        try {
            Files.delete(objectPath);
            logger.info("Deleted object: {}/{}", bucket, objectKey);
            
            // 清理空目录（注释掉了，但不影响核心功能）
            // cleanEmptyDirectories(objectPath.getParent(), getBucketPath(bucket));
        } catch (IOException e) {
            logger.error("Failed to delete object: {}/{}", bucket, objectKey, e);
            throw new ObsException(ObsException.ErrorCode.INTERNAL_ERROR, e);
        }
    }
    
    /**
     * 获取对象元数据
     */
    public ObjectMetadata getObjectMetadata(String bucket, String objectKey) {
        Path objectPath = getObjectPath(bucket, objectKey);
        
        if (!Files.exists(objectPath) || !Files.isRegularFile(objectPath)) {
            throw new ObsException(ObsException.ErrorCode.NO_SUCH_KEY);
        }
        
        try {
            BasicFileAttributes attrs = Files.readAttributes(objectPath, BasicFileAttributes.class);
            
            ObjectMetadata metadata = new ObjectMetadata();
            metadata.setKey(objectKey);
            metadata.setSize(attrs.size());
            metadata.setLastModified(LocalDateTime.ofInstant(
                    attrs.lastModifiedTime().toInstant(), ZoneId.systemDefault()));
            metadata.setContentType(ContentTypeUtils.getContentType(objectKey));
            metadata.setEtag(FileUtils.calculateMD5(objectPath));
            
            return metadata;
        } catch (IOException e) {
            logger.error("Failed to get metadata for: {}/{}", bucket, objectKey, e);
            throw new ObsException(ObsException.ErrorCode.INTERNAL_ERROR, e);
        }
    }
    
    /**
     * 列出对象
     */
    public List<ObjectMetadata> listObjects(String bucket, String prefix, int limit, int offset) {
        if (!bucketExists(bucket)) {
            throw new ObsException(ObsException.ErrorCode.NO_SUCH_BUCKET);
        }
        
        Path bucketPath = getBucketPath(bucket);
        List<ObjectMetadata> objects = new ArrayList<>();
        
        try (Stream<Path> stream = Files.walk(bucketPath)) {
            List<Path> files = stream
                    .filter(Files::isRegularFile)
                    .filter(path -> {
                        String relativePath = bucketPath.relativize(path).toString()
                                .replace("\\", "/");
                        return prefix == null || prefix.isEmpty() || 
                               relativePath.startsWith(prefix);
                    })
                    .sorted()
                    .skip(offset)
                    .limit(limit > 0 ? limit : Long.MAX_VALUE)
                    .toList();
            
            for (Path file : files) {
                String objectKey = bucketPath.relativize(file).toString()
                        .replace("\\", "/");
                try {
                    objects.add(getObjectMetadata(bucket, objectKey));
                } catch (Exception e) {
                    logger.warn("Failed to get metadata for: {}", objectKey, e);
                }
            }
        } catch (IOException e) {
            logger.error("Failed to list objects in bucket: {}", bucket, e);
            throw new ObsException(ObsException.ErrorCode.INTERNAL_ERROR, e);
        }
        
        return objects;
    }
    
    /**
     * 统计对象数量
     */
    public int countObjects(String bucket, String prefix) {
        if (!bucketExists(bucket)) {
            return 0;
        }
        
        Path bucketPath = getBucketPath(bucket);
        
        try (Stream<Path> stream = Files.walk(bucketPath)) {
            return (int) stream
                    .filter(Files::isRegularFile)
                    .filter(path -> {
                        String relativePath = bucketPath.relativize(path).toString()
                                .replace("\\", "/");
                        return prefix == null || prefix.isEmpty() || 
                               relativePath.startsWith(prefix);
                    })
                    .count();
        } catch (IOException e) {
            logger.error("Failed to count objects in bucket: {}", bucket, e);
            return 0;
        }
    }
    
    /**
     * 获取文件大小
     */
    public long getObjectSize(String bucket, String objectKey) {
        Path objectPath = getObjectPath(bucket, objectKey);
        try {
            return Files.size(objectPath);
        } catch (IOException e) {
            return 0;
        }
    }
    
    /**
     * 清理空目录
     */
    private void cleanEmptyDirectories(Path startDir, Path stopDir) {
        Path current = startDir;
        while (current != null && !current.equals(stopDir) && current.startsWith(stopDir)) {
            try {
                if (Files.isDirectory(current) && isDirectoryEmpty(current)) {
                    Files.delete(current);
                    logger.debug("Deleted empty directory: {}", current);
                } else {
                    break;
                }
            } catch (IOException e) {
                break;
            }
            current = current.getParent();
        }
    }
    
    private boolean isDirectoryEmpty(Path dir) throws IOException {
        try (Stream<Path> entries = Files.list(dir)) {
            return entries.findFirst().isEmpty();
        }
    }
}
