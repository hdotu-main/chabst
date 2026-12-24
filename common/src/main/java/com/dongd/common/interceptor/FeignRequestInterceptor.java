package com.dongd.common.interceptor;

import com.dongd.common.util.UserHolder;
import feign.RequestInterceptor;
import feign.RequestTemplate;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Order(0)
@Component
public class FeignRequestInterceptor implements RequestInterceptor {

    @Override
    public void apply(RequestTemplate template) {
        // 标识这是内部 Feign 调用
        template.header("X-Internal-Request", "true");
        Long userId = UserHolder.getUserId();
        if (userId != null)
            template.header("userId", userId.toString());
    }
}
