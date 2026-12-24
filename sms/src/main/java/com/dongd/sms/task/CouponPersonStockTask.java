package com.dongd.sms.task;

import com.dongd.sms.pojo.entity.Coupon;
import com.dongd.sms.pojo.entity.CouponMemberRelation;
import com.dongd.sms.service.ICouponMemberRelationService;
import com.dongd.sms.service.ICouponService;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

@Component
@RequiredArgsConstructor
public class CouponPersonStockTask {

    private final ICouponMemberRelationService couponMemberRelationService;
    private final ICouponService couponService;

    @Scheduled(cron = "0 0 0 * * 0")
    public void resetCouponPersonStock() {
        List<Long> couponIds = couponService.lambdaQuery()
                .lt(Coupon::getEndTime, LocalDateTime.now().minusDays(7))
                .list()
                .stream()
                .map(Coupon::getId)
                .toList();

        if (couponIds == null || couponIds.isEmpty()) {
            return;
        }
        couponMemberRelationService.lambdaUpdate()
                .in(CouponMemberRelation::getCouponId, couponIds)
                .remove();
    }
}
