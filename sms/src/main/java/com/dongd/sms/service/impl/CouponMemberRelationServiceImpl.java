package com.dongd.sms.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.dongd.common.constant.RedisConstant;
import com.dongd.common.util.Result;
import com.dongd.common.util.UserHolder;
import com.dongd.sms.mapper.CouponMemberRelationMapper;
import com.dongd.sms.pojo.entity.Coupon;
import com.dongd.sms.pojo.entity.CouponMemberRelation;
import com.dongd.sms.pojo.vo.CouponBasicVo;
import com.dongd.sms.service.ICouponMemberRelationService;
import com.dongd.sms.service.ICouponService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.context.annotation.Lazy;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * <p>
 * 优惠券与会员关系 服务实现类
 * </p>
 *
 * @author Ascence
 * @since 2026-01-26
 */
@Slf4j
@Service
@RequiredArgsConstructor(onConstructor_ = @Lazy)
public class CouponMemberRelationServiceImpl extends ServiceImpl<CouponMemberRelationMapper, CouponMemberRelation> implements ICouponMemberRelationService {

    /** 可领取 */
    private static final int STATUS_CLAIMABLE = 0;
    /** 已领完 */
    private static final int STATUS_SOLD_OUT = 1;
    /** 已达个人领取上限 */
    private static final int STATUS_LIMIT_REACHED = 2;
    /** 领取未开始 */
    private static final int STATUS_NOT_STARTED = 3;
    /** 已结束 */
    private static final int STATUS_ENDED = 4;
    /** 今日已领过 */
    private static final int STATUS_TODAY_CLAIMED = 5;

    /** 优惠券基础信息本地缓存时长（毫秒），库存仍由数据库原子更新校验 */
    private static final long COUPON_CACHE_TTL_MILLIS = 3000L;

    private final StringRedisTemplate template;
    private final ICouponService couponService;
    private final Map<Long, CouponCacheEntry> couponCache = new ConcurrentHashMap<>();

    private record CouponCacheEntry(Coupon coupon, long expireAt) {
    }

    @Override
    @CacheEvict(value = "coupon:user", key = "'user:' + T(com.dongd.common.util.UserHolder).getUserId()")
    public Result<Coupon> collect() {
        Long userId = UserHolder.getUserId();
        if (userId == null) {
            return Result.error("请先登录");
        }
        if (isTodayClaimed(userId)) {
            return Result.error("你今天已经领取过了");
        }
        LocalDateTime now = LocalDateTime.now();
        List<Coupon> couponList = couponService.lambdaQuery()
                .gt(Coupon::getPublishedCount, 0)
                .apply("published_count > collected_count")
                .le(Coupon::getBeginTime, now)
                .ge(Coupon::getEndTime, now)
                .le(Coupon::getCollectTime, now)
                .list();
        if (couponList == null || couponList.isEmpty()) {
            return Result.error("暂无可领取的优惠券");
        }

        // 过滤掉本人已达到领取上限的优惠券
        Map<Long, Integer> ownedMap = lambdaQuery()
                .eq(CouponMemberRelation::getMemberId, userId)
                .list()
                .stream()
                .collect(Collectors.toMap(CouponMemberRelation::getCouponId,
                        relation -> relation.getCouponCount() == null ? 0 : relation.getCouponCount(),
                        Integer::sum));
        List<Coupon> availableList = couponList.stream()
                .filter(coupon -> {
                    int owned = ownedMap.getOrDefault(coupon.getId(), 0);
                    return owned < resolveCollectLimit(coupon);
                })
                .collect(Collectors.toList());
        if (availableList.isEmpty()) {
            return Result.error("暂无可领取的优惠券");
        }

        Collections.shuffle(availableList);
        return doCollect(userId, availableList.get(0));
    }

    @Override
    @CacheEvict(value = "coupon:user", key = "'user:' + T(com.dongd.common.util.UserHolder).getUserId()")
    public Result<Coupon> collect(Long couponId) {
        Long userId = UserHolder.getUserId();
        if (userId == null) {
            return Result.error("请先登录");
        }
        if (couponId == null) {
            return Result.error("优惠券id不能为空");
        }
        Coupon coupon = getCouponCached(couponId);
        if (coupon == null) {
            return Result.error("优惠券不存在");
        }
        LocalDateTime now = LocalDateTime.now();
        if (coupon.getCollectTime() != null && now.isBefore(coupon.getCollectTime())) {
            return Result.error("优惠券尚未开始领取");
        }
        if (coupon.getBeginTime() != null && now.isBefore(coupon.getBeginTime())) {
            return Result.error("优惠券尚未生效");
        }
        if (coupon.getEndTime() != null && now.isAfter(coupon.getEndTime())) {
            return Result.error("优惠券已过期");
        }
        if (coupon.getPublishedCount() == null || coupon.getPublishedCount() <= 0
                || (coupon.getCollectedCount() != null && coupon.getCollectedCount() >= coupon.getPublishedCount())) {
            return Result.error("优惠券已领完");
        }
        if (isTodayClaimed(userId)) {
            return Result.error("你今天已经领取过了");
        }
        return doCollect(userId, coupon);
    }

    @Override
    public Result<List<CouponBasicVo>> listClaimable() {
        Long userId = UserHolder.getUserId();
        if (userId == null) {
            return Result.error("请先登录");
        }
        LocalDateTime now = LocalDateTime.now();
        List<CouponBasicVo> list = baseMapper.listClaimable(userId, now);
        boolean todayClaimed = isTodayClaimed(userId);
        for (CouponBasicVo vo : list) {
            int owned = vo.getStock() == null ? 0 : vo.getStock();
            int limit = vo.getCollectLimit() == null || vo.getCollectLimit() <= 0 ? 1 : vo.getCollectLimit();
            int remain = vo.getRemainCount() == null ? 0 : vo.getRemainCount();
            if (vo.getEndTime() != null && now.isAfter(vo.getEndTime())) {
                vo.setStatus(STATUS_ENDED);
            } else if ((vo.getCollectTime() != null && now.isBefore(vo.getCollectTime()))
                    || (vo.getBeginTime() != null && now.isBefore(vo.getBeginTime()))) {
                vo.setStatus(STATUS_NOT_STARTED);
            } else if (remain <= 0) {
                vo.setStatus(STATUS_SOLD_OUT);
            } else if (owned >= limit) {
                vo.setStatus(STATUS_LIMIT_REACHED);
            } else if (todayClaimed) {
                vo.setStatus(STATUS_TODAY_CLAIMED);
            } else {
                vo.setStatus(STATUS_CLAIMABLE);
            }
        }
        list.sort(Comparator.comparingInt(CouponBasicVo::getStatus)
                .thenComparing(CouponBasicVo::getEndTime, Comparator.nullsLast(Comparator.naturalOrder())));
        return Result.success(list);
    }

    @Override
    public Result<List<CouponBasicVo>> listMine() {
        Long userId = UserHolder.getUserId();
        if (userId == null) {
            return Result.error("请先登录");
        }
        return Result.success(baseMapper.listMine(userId));
    }

    /**
     * 执行领取：Redis 占位每日领取资格 -> 先累加用户持有数量 -> 最后原子占用优惠券库存。
     * <p>
     * 将热点优惠券库存行的 UPDATE 放到最后并以自动提交执行，缩短热行锁持有时间，
     * 避免高并发下 100 个事务串行排队；失败时通过补偿 SQL / Redis 移除回滚。
     * </p>
     */
    private Result<Coupon> doCollect(Long userId, Coupon coupon) {
        LocalDateTime now = LocalDateTime.now();
        Long added = template.opsForSet().add(RedisConstant.COUPON, userId.toString());
        if (added == null || added == 0) {
            return Result.error("你今天已经领取过了");
        }
        boolean relationChanged = false;
        try {
            int changed = baseMapper.increaseCouponCount(userId, coupon.getId(), resolveCollectLimit(coupon));
            if (changed <= 0) {
                template.opsForSet().remove(RedisConstant.COUPON, userId.toString());
                return Result.error("已达到该优惠券领取上限");
            }
            relationChanged = true;
            boolean stockClaimed = couponService.increaseCollectedCount(coupon.getId(), now) > 0;
            if (!stockClaimed) {
                revertRelationQuietly(userId, coupon.getId());
                template.opsForSet().remove(RedisConstant.COUPON, userId.toString());
                return Result.error("优惠券已领完");
            }
        } catch (Exception e) {
            if (relationChanged) {
                revertRelationQuietly(userId, coupon.getId());
            }
            template.opsForSet().remove(RedisConstant.COUPON, userId.toString());
            throw new RuntimeException("领取优惠券失败", e);
        }
        return Result.success(coupon);
    }

    private void revertRelationQuietly(Long userId, Long couponId) {
        try {
            baseMapper.decreaseCouponCount(userId, couponId);
        } catch (Exception e) {
            log.warn("回滚优惠券持有数量失败: userId={}, couponId={}, error={}", userId, couponId, e.getMessage());
        }
    }

    private Coupon getCouponCached(Long couponId) {
        long now = System.currentTimeMillis();
        CouponCacheEntry entry = couponCache.get(couponId);
        if (entry != null && entry.expireAt() > now) {
            return entry.coupon();
        }
        Coupon coupon = couponService.getById(couponId);
        if (coupon != null) {
            if (couponCache.size() >= 256) {
                couponCache.entrySet().removeIf(e -> e.getValue().expireAt() <= now);
                if (couponCache.size() >= 256) {
                    couponCache.clear();
                }
            }
            couponCache.put(couponId, new CouponCacheEntry(coupon, now + COUPON_CACHE_TTL_MILLIS));
        } else if (entry != null) {
            couponCache.remove(couponId);
        }
        return coupon;
    }

    private boolean isTodayClaimed(Long userId) {
        return Boolean.TRUE.equals(template.opsForSet().isMember(RedisConstant.COUPON, userId.toString()));
    }

    private int resolveCollectLimit(Coupon coupon) {
        return coupon.getCollectLimit() == null || coupon.getCollectLimit() <= 0 ? 1 : coupon.getCollectLimit();
    }
}
