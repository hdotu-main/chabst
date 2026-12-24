package com.dongd.common.handler;

import com.dongd.common.util.Result;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.annotation.Order;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Spring Security 异常处理器
 * 只有当 Spring Security 在类路径中时才会生效
 */
@Slf4j
@Order(2)
@RestControllerAdvice
public class FinalExceptionHandler {

    @ExceptionHandler(Exception.class)
    public Result<Void> handleException(Exception e) {
        log.error("异常: {}", e.getMessage(), e);
        return Result.error("异常: " + e.getMessage());
    }
}
