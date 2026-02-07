package com.obs.mock.model;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDateTime;

/**
 * 文件元数据模型
 * 对应 OBS 对象的元数据信息
 */
public class ObjectMetadata {
    
    @JsonProperty("key")
    private String key;
    
    @JsonProperty("size")
    private long size;
    
    @JsonProperty("lastModified")
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'")
    private LocalDateTime lastModified;
    
    @JsonProperty("contentType")
    private String contentType;
    
    @JsonProperty("etag")
    private String etag;
    
    public ObjectMetadata() {
    }
    
    public ObjectMetadata(String key, long size, LocalDateTime lastModified, String contentType) {
        this.key = key;
        this.size = size;
        this.lastModified = lastModified;
        this.contentType = contentType;
    }
    
    // Getters and Setters
    public String getKey() {
        return key;
    }
    
    public void setKey(String key) {
        this.key = key;
    }
    
    public long getSize() {
        return size;
    }
    
    public void setSize(long size) {
        this.size = size;
    }
    
    public LocalDateTime getLastModified() {
        return lastModified;
    }
    
    public void setLastModified(LocalDateTime lastModified) {
        this.lastModified = lastModified;
    }
    
    public String getContentType() {
        return contentType;
    }
    
    public void setContentType(String contentType) {
        this.contentType = contentType;
    }
    
    public String getEtag() {
        return etag;
    }
    
    public void setEtag(String etag) {
        this.etag = etag;
    }
    
    @Override
    public String toString() {
        return "ObjectMetadata{" +
                "key='" + key + '\'' +
                ", size=" + size +
                ", lastModified=" + lastModified +
                ", contentType='" + contentType + '\'' +
                '}';
    }
}
