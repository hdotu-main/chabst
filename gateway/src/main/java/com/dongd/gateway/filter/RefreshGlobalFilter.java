package com.dongd.gateway.filter;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.dongd.common.constant.RedisConstant;
import com.dongd.common.util.JwtUtil;
import com.dongd.common.util.Result;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.ReactiveStringRedisTemplate;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;

@Slf4j
@Order(0)
@Component
@RequiredArgsConstructor
public class RefreshGlobalFilter implements GlobalFilter {

    private final JwtUtil jwtUtil;
    private final ReactiveStringRedisTemplate reactiveStringRedisTemplate;

    private static final Set<String> WHITE_LIST = Set.of(
            "/crm/webSocket",
            "/crm/auth/captcha",
            "/crm/auth/code",
            "/crm/auth/register",
            "/crm/auth/login",
            "/crm/auth/findPassword",
            "/crm/auth/resetPassword",
            "/crm/admin/captcha",
            "/crm/admin/login"
    );

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        // 清理客户端伪造的内部请求头，防止越权
        ServerHttpRequest cleanRequest = exchange.getRequest().mutate()
                .headers(headers -> {
                    headers.remove("userId");
                    headers.remove("userType");
                    headers.remove("X-Internal-Request");
                })
                .build();
        ServerWebExchange cleanExchange = exchange.mutate().request(cleanRequest).build();
        ServerHttpRequest request = cleanExchange.getRequest();
        if (isWhiteListed(request.getPath().value())) {
            return chain.filter(cleanExchange);
        }

        List<String> headers = request.getHeaders().get("Authorization");
        if (CollUtil.isNotEmpty(headers) && StrUtil.isNotEmpty(headers.get(0)) && headers.get(0).startsWith("Bearer ")) {
            String token = headers.get(0).substring(7);
            if (jwtUtil.isExpired(token)) {
                // 无效/过期 Token 不注入身份信息，公共接口仍可匿名访问，受保护接口由下游返回 401
                return chain.filter(cleanExchange);
            }
            Long userId = jwtUtil.getUserId(token);
            String userType = jwtUtil.getUserType(token);
            String tokenId = jwtUtil.getTokenId(token);

            if (userId != null && userType != null && StrUtil.isNotBlank(tokenId)) {
                // 单点登录：校验 Token 是否为该账号当前唯一有效会话
                String sessionKey = RedisConstant.SSO_TOKEN + userType + ":" + userId;
                return reactiveStringRedisTemplate.opsForValue().get(sessionKey)
                        .defaultIfEmpty("")
                        .flatMap(activeTokenId -> {
                            if (tokenId.equals(activeTokenId)) {
                                ServerWebExchange ex = cleanExchange.mutate()
                                        .request(builder -> builder.header("userId", userId.toString()).header("userType", userType))
                                        .build();
                                return chain.filter(ex);
                            }
                            // 会话已被新登录顶替或已退出，明确告知前端原因
                            return unauthorized(cleanExchange, "您的账号已在其他设备登录，当前设备已下线，请重新登录");
                        })
                        .onErrorResume(e -> {
                            log.error("单点登录会话校验异常: {}", e.getMessage());
                            return chain.filter(cleanExchange);
                        });
            }
        }

        return chain.filter(cleanExchange);
    }

    /**
     * 直接返回 401 及具体提示，供前端区分“已过期”与“被顶下线”
     */
    private Mono<Void> unauthorized(ServerWebExchange exchange, String message) {
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(HttpStatus.UNAUTHORIZED);
        response.getHeaders().setContentType(MediaType.parseMediaType("application/json;charset=UTF-8"));
        Result<Void> result = Result.error(message);
        result.setCode("401");
        byte[] bytes = JSONUtil.toJsonStr(result).getBytes(StandardCharsets.UTF_8);
        return response.writeWith(Mono.just(response.bufferFactory().wrap(bytes)));
    }

    private boolean isWhiteListed(String path) {
        return WHITE_LIST.stream().anyMatch(path::startsWith);
    }
}
