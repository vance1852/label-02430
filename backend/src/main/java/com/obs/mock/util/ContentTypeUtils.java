package com.obs.mock.util;

import java.util.HashMap;
import java.util.Map;

/**
 * Content-Type 工具类
 * 根据文件扩展名推断 MIME 类型
 */
public class ContentTypeUtils {
    
    private static final Map<String, String> MIME_TYPES = new HashMap<>();
    private static final String DEFAULT_CONTENT_TYPE = "application/octet-stream";
    
    static {
        // 文本类型
        MIME_TYPES.put("txt", "text/plain");
        MIME_TYPES.put("html", "text/html");
        MIME_TYPES.put("htm", "text/html");
        MIME_TYPES.put("css", "text/css");
        MIME_TYPES.put("js", "application/javascript");
        MIME_TYPES.put("json", "application/json");
        MIME_TYPES.put("xml", "application/xml");
        MIME_TYPES.put("csv", "text/csv");
        MIME_TYPES.put("md", "text/markdown");
        
        // 图片类型
        MIME_TYPES.put("jpg", "image/jpeg");
        MIME_TYPES.put("jpeg", "image/jpeg");
        MIME_TYPES.put("png", "image/png");
        MIME_TYPES.put("gif", "image/gif");
        MIME_TYPES.put("bmp", "image/bmp");
        MIME_TYPES.put("webp", "image/webp");
        MIME_TYPES.put("svg", "image/svg+xml");
        MIME_TYPES.put("ico", "image/x-icon");
        
        // 音频类型
        MIME_TYPES.put("mp3", "audio/mpeg");
        MIME_TYPES.put("wav", "audio/wav");
        MIME_TYPES.put("ogg", "audio/ogg");
        MIME_TYPES.put("flac", "audio/flac");
        
        // 视频类型
        MIME_TYPES.put("mp4", "video/mp4");
        MIME_TYPES.put("webm", "video/webm");
        MIME_TYPES.put("avi", "video/x-msvideo");
        MIME_TYPES.put("mov", "video/quicktime");
        MIME_TYPES.put("mkv", "video/x-matroska");
        
        // 文档类型
        MIME_TYPES.put("pdf", "application/pdf");
        MIME_TYPES.put("doc", "application/msword");
        MIME_TYPES.put("docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document");
        MIME_TYPES.put("xls", "application/vnd.ms-excel");
        MIME_TYPES.put("xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        MIME_TYPES.put("ppt", "application/vnd.ms-powerpoint");
        MIME_TYPES.put("pptx", "application/vnd.openxmlformats-officedocument.presentationml.presentation");
        
        // 压缩类型
        MIME_TYPES.put("zip", "application/zip");
        MIME_TYPES.put("rar", "application/vnd.rar");
        MIME_TYPES.put("7z", "application/x-7z-compressed");
        MIME_TYPES.put("tar", "application/x-tar");
        MIME_TYPES.put("gz", "application/gzip");
        
        // 其他
        MIME_TYPES.put("jar", "application/java-archive");
        MIME_TYPES.put("war", "application/java-archive");
        MIME_TYPES.put("exe", "application/x-msdownload");
    }
    
    private ContentTypeUtils() {
        // 工具类禁止实例化
    }
    
    /**
     * 根据文件名获取 Content-Type
     *
     * @param filename 文件名
     * @return MIME 类型
     */
    public static String getContentType(String filename) {
        if (filename == null || filename.isEmpty()) {
            return DEFAULT_CONTENT_TYPE;
        }
        
        int lastDotIndex = filename.lastIndexOf('.');
        if (lastDotIndex == -1 || lastDotIndex == filename.length() - 1) {
            return DEFAULT_CONTENT_TYPE;
        }
        
        String extension = filename.substring(lastDotIndex + 1).toLowerCase();
        return MIME_TYPES.getOrDefault(extension, DEFAULT_CONTENT_TYPE);
    }
    
    /**
     * 判断是否为文本类型
     *
     * @param contentType MIME 类型
     * @return 是否为文本类型
     */
    public static boolean isTextType(String contentType) {
        if (contentType == null) {
            return false;
        }
        return contentType.startsWith("text/") || 
               contentType.equals("application/json") ||
               contentType.equals("application/xml") ||
               contentType.equals("application/javascript");
    }
    
    /**
     * 获取默认 Content-Type
     *
     * @return 默认 MIME 类型
     */
    public static String getDefaultContentType() {
        return DEFAULT_CONTENT_TYPE;
    }
}
