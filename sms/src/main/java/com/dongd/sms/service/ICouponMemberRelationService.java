package com.dongd.sms.service;

import com.dongd.common.util.Result;
import com.dongd.sms.pojo.entity.Coupon;
import com.dongd.sms.pojo.entity.CouponMemberRelation;
import com.baomidou.mybatisplus.extension.service.IService;
import com.dongd.sms.pojo.vo.CouponBasicVo;

import java.util.List;

/**
 * <p>
 * 优惠券与会员关系 服务类
 * </p>
 *
 * @author Ascence
 * @since 2026-01-26
 */
public interface ICouponMemberRelationService extends IService<CouponMemberRelation> {

    Result<Coupon> collect();

    Result<Coupon> collect(Long couponId);

    Result<List<CouponBasicVo>> listClaimable();

    Result<List<CouponBasicVo>> listMine();
}
