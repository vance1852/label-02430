package com.obs.mock.model;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * 错误响应模型
 * 对应 OBS 风格的错误响应格式
 */
public class ErrorResponse {
    
    @JsonProperty("Code")
    private String code;
    
    @JsonProperty("Message")
    private String message;
    
    @JsonProperty("RequestId")
    private String requestId;
    
    @JsonProperty("HostId")
    private String hostId;
    
    public ErrorResponse() {
    }
    
    public ErrorResponse(String code, String message) {
        this.code = code;
        this.message = message;
        this.requestId = generateRequestId();
        this.hostId = "obs-mock-service";
    }
    
    public ErrorResponse(String code, String message, String requestId) {
        this.code = code;
        this.message = message;
        this.requestId = requestId;
        this.hostId = "obs-mock-service";
    }
    
    private String generateRequestId() {
        return "REQ-" + System.currentTimeMillis() + "-" + 
               String.format("%04d", (int)(Math.random() * 10000));
    }
    
    // Getters and Setters
    public String getCode() {
        return code;
    }
    
    public void setCode(String code) {
        this.code = code;
    }
    
    public String getMessage() {
        return message;
    }
    
    public void setMessage(String message) {
        this.message = message;
    }
    
    public String getRequestId() {
        return requestId;
    }
    
    public void setRequestId(String requestId) {
        this.requestId = requestId;
    }
    
    public String getHostId() {
        return hostId;
    }
    
    public void setHostId(String hostId) {
        this.hostId = hostId;
    }
    
    @Override
    public String toString() {
        return "ErrorResponse{" +
                "code='" + code + '\'' +
                ", message='" + message + '\'' +
                ", requestId='" + requestId + '\'' +
                '}';
    }
}
