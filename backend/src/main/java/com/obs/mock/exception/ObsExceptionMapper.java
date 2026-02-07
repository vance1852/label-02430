package com.obs.mock.exception;

import com.obs.mock.model.ErrorResponse;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 全局异常映射器
 * 将异常转换为 OBS 风格的错误响应
 */
@Provider
public class ObsExceptionMapper implements ExceptionMapper<Throwable> {
    
    private static final Logger logger = LoggerFactory.getLogger(ObsExceptionMapper.class);
    
    @Override
    public Response toResponse(Throwable exception) {
        if (exception instanceof ObsException obsException) {
            return handleObsException(obsException);
        }
        
        // 处理其他未知异常
        return handleUnknownException(exception);
    }
    
    private Response handleObsException(ObsException exception) {
        logger.warn("OBS Exception: code={}, message={}", 
                exception.getCode(), exception.getMessage());
        
        ErrorResponse errorResponse = new ErrorResponse(
                exception.getCode(),
                exception.getMessage()
        );
        
        return Response.status(exception.getHttpStatus())
                .entity(errorResponse)
                .type(MediaType.APPLICATION_JSON)
                .build();
    }
    
    private Response handleUnknownException(Throwable exception) {
        logger.error("Unexpected error occurred", exception);
        
        ErrorResponse errorResponse = new ErrorResponse(
                ObsException.ErrorCode.INTERNAL_ERROR.getCode(),
                ObsException.ErrorCode.INTERNAL_ERROR.getMessage()
        );
        
        return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                .entity(errorResponse)
                .type(MediaType.APPLICATION_JSON)
                .build();
    }
}
