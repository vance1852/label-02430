package com.obs.mock.util;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/**
 * 文件操作工具类
 */
public class FileUtils {
    
    private static final int BUFFER_SIZE = 8192;
    
    private FileUtils() {
        // 工具类禁止实例化
    }
    
    /**
     * 复制输入流到输出流
     *
     * @param input  输入流
     * @param output 输出流
     * @return 复制的字节数
     * @throws IOException IO 异常
     */
    public static long copy(InputStream input, OutputStream output) throws IOException {
        return copy(input, output, -1);
    }
    
    /**
     * 复制输入流到输出流，带大小限制
     *
     * @param input    输入流
     * @param output   输出流
     * @param maxBytes 最大字节数限制，-1 表示无限制
     * @return 复制的字节数
     * @throws IOException              IO 异常
     * @throws FileSizeLimitException   超过大小限制时抛出
     */
    public static long copy(InputStream input, OutputStream output, long maxBytes) throws IOException {
        byte[] buffer = new byte[BUFFER_SIZE];
        long count = 0;
        int n;
        while ((n = input.read(buffer)) != -1) {
            count += n;
            // 检查是否超过限制
            if (maxBytes > 0 && count > maxBytes) {
                throw new FileSizeLimitException(
                    "File size exceeds limit: " + formatSize(maxBytes) + ", actual: " + formatSize(count));
            }
            output.write(buffer, 0, n);
        }
        return count;
    }
    
    /**
     * 文件大小超限异常
     */
    public static class FileSizeLimitException extends IOException {
        public FileSizeLimitException(String message) {
            super(message);
        }
    }
    
    /**
     * 计算文件的 MD5 哈希值
     *
     * @param path 文件路径
     * @return MD5 哈希值（十六进制字符串）
     * @throws IOException IO 异常
     */
    public static String calculateMD5(Path path) throws IOException {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            try (InputStream is = Files.newInputStream(path)) {
                byte[] buffer = new byte[BUFFER_SIZE];
                int read;
                while ((read = is.read(buffer)) != -1) {
                    md.update(buffer, 0, read);
                }
            }
            byte[] digest = md.digest();
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("MD5 algorithm not available", e);
        }
    }
    
    /**
     * 计算输入流的 MD5 哈希值
     *
     * @param input 输入流
     * @return MD5 哈希值（十六进制字符串）
     * @throws IOException IO 异常
     */
    public static String calculateMD5(InputStream input) throws IOException {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            byte[] buffer = new byte[BUFFER_SIZE];
            int read;
            while ((read = input.read(buffer)) != -1) {
                md.update(buffer, 0, read);
            }
            byte[] digest = md.digest();
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("MD5 algorithm not available", e);
        }
    }
    
    /**
     * 格式化文件大小
     *
     * @param size 文件大小（字节）
     * @return 格式化后的字符串
     */
    public static String formatSize(long size) {
        if (size < 1024) {
            return size + " B";
        } else if (size < 1024 * 1024) {
            return String.format("%.2f KB", size / 1024.0);
        } else if (size < 1024 * 1024 * 1024) {
            return String.format("%.2f MB", size / (1024.0 * 1024));
        } else {
            return String.format("%.2f GB", size / (1024.0 * 1024 * 1024));
        }
    }
    
    /**
     * 验证 bucket 名称是否合法
     *
     * @param bucket bucket 名称
     * @return 是否合法
     */
    public static boolean isValidBucketName(String bucket) {
        if (bucket == null || bucket.isEmpty()) {
            return false;
        }
        // bucket 名称规则：3-63 个字符，只能包含小写字母、数字和连字符
        if (bucket.length() < 3 || bucket.length() > 63) {
            return false;
        }
        return bucket.matches("^[a-z0-9][a-z0-9-]*[a-z0-9]$") || 
               (bucket.length() == 3 && bucket.matches("^[a-z0-9]+$"));
    }
    
    /**
     * 验证 objectKey 是否合法
     *
     * @param objectKey 对象键
     * @return 是否合法
     */
    public static boolean isValidObjectKey(String objectKey) {
        if (objectKey == null || objectKey.isEmpty()) {
            return false;
        }
        // objectKey 长度限制：1-1024 个字符
        if (objectKey.length() > 1024) {
            return false;
        }
        // 不能以 / 开头，不能包含连续的 /
        if (objectKey.startsWith("/") || objectKey.contains("//")) {
            return false;
        }
        // 不能包含特殊字符
        return !objectKey.contains("\\") && !objectKey.contains("\0");
    }
    
    /**
     * 规范化 objectKey
     *
     * @param objectKey 原始 objectKey
     * @return 规范化后的 objectKey
     */
    public static String normalizeObjectKey(String objectKey) {
        if (objectKey == null) {
            return null;
        }
        // 移除开头的 /
        String normalized = objectKey;
        while (normalized.startsWith("/")) {
            normalized = normalized.substring(1);
        }
        return normalized;
    }
}
