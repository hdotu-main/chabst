package com.dongd.sms.mapper;

import com.dongd.sms.pojo.entity.Coupon;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dongd.sms.pojo.vo.CouponVo;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;

/**
 * <p>
 * 优惠券 Mapper 接口
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
public interface CouponMapper extends BaseMapper<Coupon> {

    CouponVo getDetailById(Long id);

    /**
     * 原子占用优惠券库存，领取数量加一。
     * 仅在可领取时间范围内且库存未领完时成功。
     */
    int increaseCollectedCount(@Param("couponId") Long couponId, @Param("now") LocalDateTime now);
}
