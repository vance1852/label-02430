package com.obs.mock.model;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/**
 * 列出对象响应模型
 * 对应 OBS ListObjects API 的响应格式
 */
public class ListObjectsResponse {
    
    @JsonProperty("bucket")
    private String bucket;
    
    @JsonProperty("prefix")
    private String prefix;
    
    @JsonProperty("maxKeys")
    private int maxKeys;
    
    @JsonProperty("isTruncated")
    private boolean isTruncated;
    
    @JsonProperty("contents")
    private List<ObjectMetadata> contents;
    
    @JsonProperty("totalCount")
    private int totalCount;
    
    @JsonProperty("offset")
    private int offset;
    
    public ListObjectsResponse() {
    }
    
    public ListObjectsResponse(String bucket, String prefix, int maxKeys, 
                                boolean isTruncated, List<ObjectMetadata> contents,
                                int totalCount, int offset) {
        this.bucket = bucket;
        this.prefix = prefix;
        this.maxKeys = maxKeys;
        this.isTruncated = isTruncated;
        this.contents = contents;
        this.totalCount = totalCount;
        this.offset = offset;
    }
    
    // Getters and Setters
    public String getBucket() {
        return bucket;
    }
    
    public void setBucket(String bucket) {
        this.bucket = bucket;
    }
    
    public String getPrefix() {
        return prefix;
    }
    
    public void setPrefix(String prefix) {
        this.prefix = prefix;
    }
    
    public int getMaxKeys() {
        return maxKeys;
    }
    
    public void setMaxKeys(int maxKeys) {
        this.maxKeys = maxKeys;
    }
    
    public boolean isTruncated() {
        return isTruncated;
    }
    
    public void setTruncated(boolean truncated) {
        isTruncated = truncated;
    }
    
    public List<ObjectMetadata> getContents() {
        return contents;
    }
    
    public void setContents(List<ObjectMetadata> contents) {
        this.contents = contents;
    }
    
    public int getTotalCount() {
        return totalCount;
    }
    
    public void setTotalCount(int totalCount) {
        this.totalCount = totalCount;
    }
    
    public int getOffset() {
        return offset;
    }
    
    public void setOffset(int offset) {
        this.offset = offset;
    }
}
