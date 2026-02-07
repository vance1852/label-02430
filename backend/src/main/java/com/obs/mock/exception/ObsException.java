package com.obs.mock.exception;

/**
 * OBS 自定义异常类
 * 封装 OBS 风格的错误码和消息
 */
public class ObsException extends RuntimeException {
    
    private final ErrorCode errorCode;
    private final int httpStatus;
    
    public ObsException(ErrorCode errorCode) {
        super(errorCode.getMessage());
        this.errorCode = errorCode;
        this.httpStatus = errorCode.getHttpStatus();
    }
    
    public ObsException(ErrorCode errorCode, String customMessage) {
        super(customMessage);
        this.errorCode = errorCode;
        this.httpStatus = errorCode.getHttpStatus();
    }
    
    public ObsException(ErrorCode errorCode, Throwable cause) {
        super(errorCode.getMessage(), cause);
        this.errorCode = errorCode;
        this.httpStatus = errorCode.getHttpStatus();
    }
    
    public ErrorCode getErrorCode() {
        return errorCode;
    }
    
    public int getHttpStatus() {
        return httpStatus;
    }
    
    public String getCode() {
        return errorCode.getCode();
    }
    
    /**
     * OBS 错误码枚举
     */
    public enum ErrorCode {
        // 4xx 客户端错误
        NO_SUCH_BUCKET("NoSuchBucket", "The specified bucket does not exist", 404),
        NO_SUCH_KEY("NoSuchKey", "The specified key does not exist", 404),
        INVALID_ARGUMENT("InvalidArgument", "Invalid argument", 400),
        INVALID_BUCKET_NAME("InvalidBucketName", "The specified bucket is not valid", 400),
        INVALID_OBJECT_KEY("InvalidObjectKey", "The specified object key is not valid", 400),
        ENTITY_TOO_LARGE("EntityTooLarge", "Your proposed upload exceeds the maximum allowed size", 400),
        MISSING_CONTENT_LENGTH("MissingContentLength", "You must provide the Content-Length HTTP header", 411),
        
        // 5xx 服务端错误
        INTERNAL_ERROR("InternalError", "We encountered an internal error. Please try again", 500),
        SERVICE_UNAVAILABLE("ServiceUnavailable", "Service is temporarily unavailable", 503);
        
        private final String code;
        private final String message;
        private final int httpStatus;
        
        ErrorCode(String code, String message, int httpStatus) {
            this.code = code;
            this.message = message;
            this.httpStatus = httpStatus;
        }
        
        public String getCode() {
            return code;
        }
        
        public String getMessage() {
            return message;
        }
        
        public int getHttpStatus() {
            return httpStatus;
        }
    }
}
