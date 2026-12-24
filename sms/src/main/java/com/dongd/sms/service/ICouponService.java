package com.dongd.sms.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.dongd.common.pojo.dto.sms.CouponDto;
import com.dongd.common.util.PageResult;
import com.dongd.common.util.Result;
import com.dongd.sms.pojo.entity.Coupon;
import com.dongd.sms.pojo.qo.CouponQo;
import com.dongd.sms.pojo.vo.CouponVo;

import java.time.LocalDateTime;
import java.util.List;

/**
 * <p>
 * 优惠券 服务类
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
public interface ICouponService extends IService<Coupon> {

    CouponVo getDetailById(Long id);

    Result<PageResult<Coupon>> pageItem(CouponQo couponQo);

    Result<Void> add(CouponDto couponDto);

    Result<Void> modifyById(CouponDto couponDto);

    Result<Void> deleteBatchByIds(List<Long> ids);

    Result<List<CouponDto>> listWholeByUserId(Long userId);

    /**
     * 原子占用优惠券库存（领取数量加一），仅在可领取时间范围内且库存未领完时成功。
     *
     * @return 影响行数，0 表示库存已领完或不在领取时间内
     */
    int increaseCollectedCount(Long couponId, LocalDateTime now);
}
