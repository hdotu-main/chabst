package com.dongd.crm.service.impl;

import com.dongd.common.constant.RedisConstant;
import com.dongd.crm.service.InterestService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
@RequiredArgsConstructor
public class InterestServiceImpl implements InterestService {

    private final StringRedisTemplate template;

    public void interestUpdate(Long categoryId, Long userId, double incr) {
        if (categoryId == null || userId == null) {
            return;
        }
        String key = RedisConstant.INTEREST + userId;
        Double value = template.opsForHash().increment(key, categoryId.toString(), incr);
        // 单分类兴趣权重超过阈值时整体衰减
        if (value != null && value > 0.02) {
            Map<Object, Object> map = template.opsForHash().entries(key);
            map.replaceAll((k, v) -> String.valueOf(Double.parseDouble(v.toString()) / 10));
            template.opsForHash().putAll(key, map);
        }
    }
}
