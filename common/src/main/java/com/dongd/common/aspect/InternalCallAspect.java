package com.dongd.common.aspect;

import com.dongd.common.constant.SecurityConstant;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Collections;

/**
 * 内部服务调用切面，用于绕过方法级权限检查（@PreAuthorize）
 */
@Slf4j
@Aspect
@Component
public class InternalCallAspect {

    /**
     * 拦截所有被 @PreAuthorize 注解修饰的方法
     * 如果是内部Feign调用，则设置临时管理员权限
     */
    @Around("@annotation(org.springframework.security.access.prepost.PreAuthorize)")
    public Object aroundPreAuthorize(ProceedingJoinPoint joinPoint) throws Throwable {
        // 检查是否为内部Feign调用
        if (isInternalFeignCall()) {
            // 设置临时管理员权限
            Authentication originalAuth = SecurityContextHolder.getContext().getAuthentication();
            try {
                // 创建一个具有管理员权限的临时认证对象
                Authentication internalAuth = new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(
                        "internal-service",
                        null,
                        Collections.singletonList(new SimpleGrantedAuthority("ROLE_ADMIN"))
                );
                SecurityContextHolder.getContext().setAuthentication(internalAuth);

                log.debug("内部Feign调用，已设置临时管理员权限");
                // 执行原方法
                return joinPoint.proceed();
            } finally {
                // 恢复原始认证信息
                SecurityContextHolder.getContext().setAuthentication(originalAuth);
                log.debug("内部Feign调用结束，已恢复原始认证信息");
            }
        }

        // 非内部调用，正常执行
        return joinPoint.proceed();
    }

    /**
     * 检查当前请求是否为内部 Feign 调用
     */
    private boolean isInternalFeignCall() {
        try {
            ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attributes != null) {
                HttpServletRequest request = attributes.getRequest();
                String internalHeader = request.getHeader(SecurityConstant.INTERNAL_REQUEST_HEADER);
                return "true".equals(internalHeader);
            }
        } catch (Exception e) {
            // 忽略异常
        }
        return false;
    }
}
