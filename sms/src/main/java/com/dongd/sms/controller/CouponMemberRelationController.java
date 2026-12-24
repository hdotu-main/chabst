package com.dongd.sms.controller;


import com.dongd.common.util.Result;
import com.dongd.common.util.UserHolder;
import jakarta.servlet.http.HttpServletRequest;
import com.dongd.sms.pojo.entity.Coupon;
import com.dongd.sms.pojo.entity.CouponMemberRelation;
import com.dongd.sms.pojo.vo.CouponBasicVo;
import com.dongd.sms.service.ICouponMemberRelationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * <p>
 * 优惠券与会员关系 前端控制器
 * </p>
 *
 * @author Ascence
 * @since 2026-01-26
 */
@Validated
@Tag(name = "优惠券与会员关系")
@RequiredArgsConstructor
@RestController
@RequestMapping("/coupon-member-relation")
public class CouponMemberRelationController {

    private final ICouponMemberRelationService couponMemberRelationService;
    private final HttpServletRequest request;

    @PreAuthorize("hasRole('USER')")
    @GetMapping("/collect")
    @Operation(summary = "随机领券")
    public Result<Coupon> collect() {
        return couponMemberRelationService.collect();
    }

    @PreAuthorize("hasRole('USER')")
    @PostMapping("/collect/{couponId}")
    @Operation(summary = "领取指定优惠券")
    public Result<Coupon> collectById(@PathVariable Long couponId) {
        return couponMemberRelationService.collect(couponId);
    }

    @PreAuthorize("hasRole('USER')")
    @GetMapping("/claimable")
    @Operation(summary = "查询可领取的优惠券列表")
    public Result<List<CouponBasicVo>> listClaimable() {
        return couponMemberRelationService.listClaimable();
    }

    @PreAuthorize("hasRole('USER')")
    @GetMapping("/list-mine")
    @Operation(summary = "查询我的优惠券")
    public Result<List<CouponBasicVo>> listMine() {
        return couponMemberRelationService.listMine();
    }

    @PreAuthorize("hasRole('USER')")
    @PutMapping("/subtract")
    @Operation(summary = "优惠券使用")
    public Result<Void> subtract(Long memberId, Long couponId) {
        if (!"true".equals(request.getHeader("X-Internal-Request"))) {
            return Result.error("无权操作");
        }
        Long targetMemberId = memberId != null ? memberId : UserHolder.getUserId();
        if (targetMemberId == null || couponId == null) {
            return Result.error("参数不能为空");
        }
        boolean updated = couponMemberRelationService.lambdaUpdate()
                .eq(CouponMemberRelation::getMemberId, targetMemberId)
                .eq(CouponMemberRelation::getCouponId, couponId)
                .gt(CouponMemberRelation::getCouponCount, 0)
                .setDecrBy(CouponMemberRelation::getCouponCount, 1)
                .update();
        return updated ? Result.success() : Result.error("优惠券数量不足");
    }

    @PreAuthorize("hasRole('USER')")
    @PutMapping("/add")
    @Operation(summary = "优惠券领取")
    public Result<Void> add(Long memberId, Long couponId) {
        if (!"true".equals(request.getHeader("X-Internal-Request"))) {
            return Result.error("无权操作");
        }
        Long targetMemberId = memberId != null ? memberId : UserHolder.getUserId();
        if (targetMemberId == null || couponId == null) {
            return Result.error("参数不能为空");
        }
        boolean updated = couponMemberRelationService.lambdaUpdate()
                .eq(CouponMemberRelation::getMemberId, targetMemberId)
                .eq(CouponMemberRelation::getCouponId, couponId)
                .setIncrBy(CouponMemberRelation::getCouponCount, 1)
                .update();
        if (!updated) {
            couponMemberRelationService.save(new CouponMemberRelation(null, targetMemberId, couponId, 1));
        }
        return Result.success();
    }
}
