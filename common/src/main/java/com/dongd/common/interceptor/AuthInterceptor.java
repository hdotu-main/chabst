package com.dongd.common.interceptor;

import com.dongd.common.pojo.annotation.PublicAccess;
import com.dongd.common.util.UserHolder;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.annotation.Order;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@Order(1)
@Component
public class AuthInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        // 检查Authorization Header
        String userId = request.getHeader("userId");
        String userType = request.getHeader("userType");
        String internalHeader = request.getHeader("X-Internal-Request");
        boolean isInternalRequest = "true".equals(internalHeader);

        // 如果是内部 Feign 调用且有 Authorization Header，需要解析 userId 传递给下游服务
        if (userId != null) {
            try {
                // 设置用户信息到ThreadLocal（内部调用和普通调用都需要）
                UserHolder.setUserId(Long.parseLong(userId));
                UserHolder.setUserType(userType);

                // 设置Spring Security认证信息
                List<SimpleGrantedAuthority> authorities = new ArrayList<>();
                if (isInternalRequest) {
                    // 内部调用给予全部权限
                    authorities.add(new SimpleGrantedAuthority("ROLE_USER"));
                    authorities.add(new SimpleGrantedAuthority("ROLE_ADMIN"));
                    authorities.add(new SimpleGrantedAuthority("ROLE_INTERNAL"));
                } else {
                    // 普通请求根据用户类型设置权限
                    if ("admin".equals(userType)) {
                        authorities.add(new SimpleGrantedAuthority("ROLE_ADMIN"));
                    } else if ("user".equals(userType)) {
                        authorities.add(new SimpleGrantedAuthority("ROLE_USER"));
                    }
                }

                UsernamePasswordAuthenticationToken authentication =
                        new UsernamePasswordAuthenticationToken(userId, null, authorities);
                SecurityContextHolder.getContext().setAuthentication(authentication);

                return true;
            } catch (Exception e) {
                log.error("Token验证失败: {}", e.getMessage());
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                return false;
            }
        }

        // 没有 Authorization Header 的处理
        if (isInternalRequest) {
            log.debug("内部调用无 Authorization Header，设置默认认证");
            List<SimpleGrantedAuthority> authorities = List.of(
                    new SimpleGrantedAuthority("ROLE_USER"),
                    new SimpleGrantedAuthority("ROLE_ADMIN"),
                    new SimpleGrantedAuthority("ROLE_INTERNAL")
            );
            UsernamePasswordAuthenticationToken authentication =
                    new UsernamePasswordAuthenticationToken("internal", null, authorities);
            SecurityContextHolder.getContext().setAuthentication(authentication);
            return true;
        }

        // 普通请求无 Authorization Header
        if (!(handler instanceof HandlerMethod handlerMethod)) {
            return true;
        }

        if (hasPublicAccess(handlerMethod)) {
            return true;
        }
        log.warn("未提供有效的Authorization Header");
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        return false;
    }

    private boolean hasPublicAccess(HandlerMethod handlerMethod) {
        if (handlerMethod.hasMethodAnnotation(PublicAccess.class)) {
            return true;
        }
        return handlerMethod.getBeanType().isAnnotationPresent(PublicAccess.class);
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        UserHolder.remove();
        SecurityContextHolder.clearContext();
    }
}
