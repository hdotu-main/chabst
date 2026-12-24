package com.dongd.sms.pojo.vo;

import com.dongd.sms.pojo.entity.Coupon;
import com.dongd.sms.pojo.entity.CouponCategoryRelation;
import com.dongd.sms.pojo.entity.CouponProductRelation;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class CouponVo extends Coupon {

    @Schema(description = "优惠券和商品分类关系集合")
    private List<CouponCategoryRelation> couponCategoryRelationList;

    @Schema(description = "优惠券和商品关系集合")
    private List<CouponProductRelation> couponProductRelationList;
}
