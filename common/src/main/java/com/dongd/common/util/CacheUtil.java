package com.dongd.common.util;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import lombok.RequiredArgsConstructor;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.function.Supplier;

@Component
@RequiredArgsConstructor
public class CacheUtil {

    private final StringRedisTemplate template;
    private final RedissonClient redissonClient;

    public <T, R> R getCache(String key, Long TTL, TimeUnit timeUnit, String lockName, Function<T, R> function, T param, Class<R> revert) {
        // 从缓存中获取数据
        String value = template.opsForValue().get(key);
        if (StrUtil.isNotEmpty(value)) {
            // 缓存中有非null并且非空字符串
            if (JSONUtil.isTypeJSONObject(value)) {
                // 缓存中存在json数据, 返回
                return JSONUtil.toBean(value, revert);
            }
            // 缓存中存在基本类型数据，返回
            return (R) value;
        }

        if (value != null && value.isEmpty()) {
            // 重复查到空值缓存，重置空值缓存时间并返回null
            template.expire(key, 5, TimeUnit.MINUTES);
            return null;
        }

        // 创建互斥锁
        RLock lock = redissonClient.getLock(lockName);

        R result = null;
        try {
            // 尝试获取锁
            boolean isSuccess = lock.tryLock(30, 10, TimeUnit.SECONDS);
            if (isSuccess) {
                // 获取锁成功，再次查询缓存确认
                value = template.opsForValue().get(key);
                if (StrUtil.isNotEmpty(value)) {
                    // 缓存中有非null并且非空字符串
                    if (JSONUtil.isTypeJSONObject(value)) {
                        // 缓存中存在json数据, 返回
                        return JSONUtil.toBean(value, revert);
                    }
                    // 缓存中存在基本类型数据，返回
                    return (R) value;
                }

                if (value != null && value.isEmpty()) {
                    // 重复查到空值缓存，重置空值缓存时间并返回null
                    template.expire(key, 5, TimeUnit.MINUTES);
                    return null;
                }

                // 从数据库获取数据
                result = function.apply(param);
                if (result == null) {
                    // 数据不存在, 属于缓存穿透问题，进行缓存空值, 然后返回null
                    template.opsForValue().set(key, "", 5, TimeUnit.MINUTES);
                    return null;
                }
                // 数据库存在数据，属于缓存击穿问题需要创建互斥锁解决，将数据写入缓存
                template.opsForValue().set(key, JSONUtil.toJsonStr(result), TTL, timeUnit);
            }
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        } finally {
            // 释放锁
            lock.unlock();
        }

        // 返回数据
        return result;
    }

    public <T, R> List<R> getCacheList(String key, Long TTL, TimeUnit timeUnit, String lockName, Function<T, List<R>> function, T param, Class<R> revert) {
        // 从缓存中获取数据
        String value = template.opsForValue().get(key);
        if (StrUtil.isNotEmpty(value)) {
            // 缓存中存在数据, 返回
            return JSONUtil.toList(value, revert);
        }

        if (value != null && value.isEmpty()) {
            // 重复查到空值缓存，重置空值缓存时间并返回null
            template.expire(key, 5, TimeUnit.MINUTES);
            return null;
        }

        // 创建互斥锁
        RLock lock = redissonClient.getLock(lockName);

        List<R> result = null;
        try {
            // 尝试获取锁
            boolean isSuccess = lock.tryLock(30, 10, TimeUnit.SECONDS);
            if (isSuccess) {
                // 再次查询缓存确认
                value = template.opsForValue().get(key);
                if (StrUtil.isNotEmpty(value)) {
                    // 缓存中存在数据, 返回
                    return JSONUtil.toList(value, revert);
                }
                if (value != null && value.isEmpty()) {
                    // 重复查到空值缓存，重置空值缓存时间并返回null
                    template.expire(key, 5, TimeUnit.MINUTES);
                    return null;
                }
                // 从数据库获取数据
                result = function.apply(param);
                if (result == null) {
                    // 数据不存在, 返回null
                    template.opsForValue().set(key, "", 5, TimeUnit.MINUTES);
                    return null;
                }
                // 将数据写入缓存
                template.opsForValue().set(key, JSONUtil.toJsonStr(result), TTL, timeUnit);
            }
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        } finally {
            // 释放锁
            lock.unlock();
        }

        // 返回数据
        return result;
    }

    public <T, R> List<R> getCacheList(String key, Long TTL, TimeUnit timeUnit, String lockName, Supplier<List<R>> supplier, Class<R> revert) {
        // 从缓存中获取数据
        String value = template.opsForValue().get(key);
        if (StrUtil.isNotEmpty(value)) {
            // 缓存中存在数据, 返回
            return JSONUtil.toList(value, revert);
        }

        if (value != null && value.isEmpty()) {
            // 重复查到空值缓存，重置空值缓存时间并返回null
            template.expire(key, 5, TimeUnit.MINUTES);
            return null;
        }

        // 创建互斥锁
        RLock lock = redissonClient.getLock(lockName);

        List<R> result = null;
        try {
            // 尝试获取锁
            boolean isSuccess = lock.tryLock(30, 10, TimeUnit.SECONDS);
            if (isSuccess) {
                // 再次查询缓存确认
                value = template.opsForValue().get(key);
                if (StrUtil.isNotEmpty(value)) {
                    // 缓存中存在数据, 返回
                    return JSONUtil.toList(value, revert);
                }
                if (value != null && value.isEmpty()) {
                    // 重复查到空值缓存，重置空值缓存时间并返回null
                    template.expire(key, 5, TimeUnit.MINUTES);
                    return null;
                }
                // 从数据库获取数据
                result = supplier.get();
                if (result == null) {
                    // 数据不存在, 返回null
                    template.opsForValue().set(key, "", 5, TimeUnit.MINUTES);
                    return null;
                }
                // 将数据写入缓存
                template.opsForValue().set(key, JSONUtil.toJsonStr(result), TTL, timeUnit);
            }
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        } finally {
            // 释放锁
            lock.unlock();
        }

        // 返回数据
        return result;
    }

    public void setCache(String key, Long TTL, TimeUnit timeUnit, Object target) {
        if (target == null) {
            return;
        }
        template.opsForValue().set(key, JSONUtil.toJsonStr(target), TTL, timeUnit);
    }
}
