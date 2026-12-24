package com.dongd.sms.pojo.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class CouponBasicVo {

    @Schema(description = "主键id")
    private Long id;

    @Schema(description = "优惠券名称")
    private String name;

    @Schema(description = "优惠券类型 0-全场赠券 1-会员赠券 2-购物赠券 3-注册赠券")
    private Byte type;

    @Schema(description = "优惠券面额")
    private BigDecimal amount;

    @Schema(description = "领取限制（每人限领数量）")
    private Integer collectLimit;

    @Schema(description = "使用范围 0-全场 1-指定分类 2-指定商品")
    private Byte useScope;

    @Schema(description = "使用门槛金额")
    private BigDecimal useThreshold;

    @Schema(description = "已发布数量")
    private Integer publishedCount;

    @Schema(description = "已领取数量")
    private Integer collectedCount;

    @Schema(description = "剩余可领取数量")
    private Integer remainCount;

    @Schema(description = "领取开始时间")
    private LocalDateTime collectTime;

    @Schema(description = "开始时间")
    private LocalDateTime beginTime;

    @Schema(description = "结束时间")
    private LocalDateTime endTime;

    @Schema(description = "持有数量（本人已领取数量）")
    private Integer stock;

    @Schema(description = "领取状态 0-可领取 1-已领完 2-已达领取上限 3-未开始 4-已结束 5-今日已领过")
    private Integer status;
}
