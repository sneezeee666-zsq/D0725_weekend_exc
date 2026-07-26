package com.nuist.exc.exception;

import com.nuist.exc.vo.Result;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalExceptionHandler {
    //引入logger
    private static Logger logger = LoggerFactory.getLogger(GlobalExceptionHandler.class);
    // 针对于自定义业务异常
    @ExceptionHandler(BusinessException.class)
    public Result<Void> handleBusinessException(BusinessException e){
        logger.warn("业务异常：{}",e.getMessage());
        return Result.error(e.getCode(),e.getMessage());
    }

    // 处理 @Valid 校验异常（作业 4.5.3）
    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(code = org.springframework.http.HttpStatus.BAD_REQUEST)
    public Result<Void> handleValidation(MethodArgumentNotValidException e){
        String msg = e.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .collect(Collectors.joining(", "));
        return Result.error(400, msg);
    }

    // 针对其他异常
    //404
    @ExceptionHandler(NoResourceFoundException.class)
    //将当前返回的响应标记为指定代码
    @ResponseStatus(code = org.springframework.http.HttpStatus.NOT_FOUND)
    public Result<Void> handle404(NoResourceFoundException e){
        return Result.error(404,"资源不存在");
    }
    //405
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    @ResponseStatus(code = org.springframework.http.HttpStatus.METHOD_NOT_ALLOWED)
    public Result<Void> handle405(HttpRequestMethodNotSupportedException e){
        return Result.error(405,"请求method不支持"+e.getMethod());
    }
    //400
    @ExceptionHandler(MissingServletRequestParameterException.class)
    @ResponseStatus(code = org.springframework.http.HttpStatus.BAD_REQUEST)
    public Result<Void> handle400(MissingServletRequestParameterException e){
        return Result.error(400,"缺少参数："+e.getParameterName());
    }
    //415
    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    @ResponseStatus(code = org.springframework.http.HttpStatus.UNSUPPORTED_MEDIA_TYPE)
    public Result<Void> handle415(HttpMediaTypeNotSupportedException e){
        return Result.error(415,"不支持的媒体类型："+e.getMessage());
    }
    //文件大小超出限制
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    @ResponseStatus(HttpStatus.PAYLOAD_TOO_LARGE)
    public Result<Void> handleMaxUploadSizeExceededException(MaxUploadSizeExceededException e){
        return Result.error(413,"文件大小超出限制");
    }
    //其他异常
    @ExceptionHandler(Exception.class)
    @ResponseStatus(code = org.springframework.http.HttpStatus.INTERNAL_SERVER_ERROR)
    public Result<Void> handleException(Exception e, HttpServletRequest request){
        logger.error("服务器异常：{}",request.getRequestURI());
        return Result.error(500,"系统繁忙，稍后重试");
    }
}
