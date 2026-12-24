package com.dongd.sms.task;

import com.dongd.common.constant.RedisConstant;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CouponCollectTask {

    private final StringRedisTemplate template;

    @Scheduled(cron = "0 0 0 * * *")
    public void resetCouponCollect() {
        template.delete(RedisConstant.COUPON);
    }
}
