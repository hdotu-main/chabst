package com.dongd.common.util;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * 基于版本号的缓存失效工具
 * <p>
 * 写操作后递增版本号，读请求读取当前版本号对应的数据key，
 * 旧版本key不再被访问并随TTL过期，避免“删除缓存后并发请求回填旧数据”的一致性问题。
 * </p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CacheVersionUtil {

    private final StringRedisTemplate template;

    /**
     * 立即递增版本号
     */
    public void bump(String versionKey) {
        try {
            template.opsForValue().increment(versionKey);
        } catch (Exception e) {
            log.warn("刷新缓存版本失败, key={}: {}", versionKey, e.getMessage());
        }
    }

    /**
     * 存在事务时在提交后递增版本号，否则立即递增
     */
    public void bumpAfterCommit(String versionKey) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    bump(versionKey);
                }
            });
        } else {
            bump(versionKey);
        }
    }
}
