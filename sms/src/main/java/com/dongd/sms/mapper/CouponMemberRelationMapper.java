package com.dongd.sms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dongd.sms.pojo.entity.CouponMemberRelation;
import com.dongd.sms.pojo.vo.CouponBasicVo;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/**
 * <p>
 * 优惠券与会员关系 Mapper 接口
 * </p>
 *
 * @author Ascence
 * @since 2026-01-26
 */
public interface CouponMemberRelationMapper extends BaseMapper<CouponMemberRelation> {

    List<CouponBasicVo> listMine(@Param("memberId") Long memberId);

    List<CouponBasicVo> listClaimable(@Param("memberId") Long memberId, @Param("now") LocalDateTime now);

    /**
     * 原子增加会员持有优惠券数量；不存在关系时插入，达到个人领取上限时不更新。
     *
     * @return 影响行数，0 表示已达到领取上限
     */
    int increaseCouponCount(@Param("memberId") Long memberId,
                            @Param("couponId") Long couponId,
                            @Param("collectLimit") Integer collectLimit);

    /**
     * 回滚会员持有优惠券数量（并发扣减库存失败时补偿使用）。
     */
    int decreaseCouponCount(@Param("memberId") Long memberId,
                            @Param("couponId") Long couponId);
}
