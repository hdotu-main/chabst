package com.dongd.oms.pojo.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * <p>
 * 订单
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("\"order\"")
@Schema(description="订单")
public class Order implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "主键id")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "订单编号")
    private String orderSn;

    @Schema(description = "会员id")
    private Long memberId;

    @Schema(description = "会员名称")
    private String memberName;

    @Schema(description = "优惠券id")
    private Long couponId;

    @Schema(description = "订单总额")
    private BigDecimal totalAmount;

    @Schema(description = "运费金额")
    private BigDecimal freightAmount;

    @Schema(description = "运费计算明细快照（JSON）")
    private String freightDetail;

    @Schema(description = "积分抵扣金额")
    private BigDecimal pointAmount;

    @Schema(description = "优惠券抵扣金额")
    private BigDecimal couponAmount;

    @Schema(description = "支付方式【0->未支付 1->支付宝 2->微信】")
    private Byte payType;

    @Schema(description = "支付渠道交易号")
    private String tradeNo;

    @Schema(description = "订单类型【0->正常订单 1->秒杀订单】")
    private Byte orderType;

    @Schema(description = "订单状态【0->待付款 1->待发货 2->已发货 3->已完成 4->已关闭 5->无效订单】")
    private Byte status;

    @Schema(description = "确认收货状态【0->未确认 1->已确认】")
    private Byte confirmStatus;

    @Schema(description = "物流公司(配送方式)")
    private String deliveryCompany;

    @Schema(description = "物流单号")
    private String deliverySn;

    @Schema(description = "下单时使用的积分")
    private BigDecimal usedPoints;

    @Schema(description = "可以获得的积分")
    private BigDecimal pointsReceive;

    @Schema(description = "实付总额")
    private BigDecimal payAmount;

    @Schema(description = "收货人姓名")
    private String receiverName;

    @Schema(description = "收货人电话")
    private String receiverPhone;

    @Schema(description = "收货人邮编")
    private String receiverPostCode;

    @Schema(description = "省份/直辖市")
    private String receiverProvince;

    @Schema(description = "城市")
    private String receiverCity;

    @Schema(description = "区")
    private String receiverRegion;

    @Schema(description = "详细地址")
    private String receiverDetailAddress;

    @Schema(description = "发票类型【0->不开发票 1->电子发票 2->纸质发票】")
    private Byte billType;

    @Schema(description = "发票抬头")
    private String billHeader;

    @Schema(description = "发票内容")
    private String billContent;

    @Schema(description = "收票人电话")
    private String billReceiverPhone;

    @Schema(description = "自动确认时间（天）")
    private Integer autoConfirmDay;

    @Schema(description = "支付时间")
    private LocalDateTime payTime;

    @Schema(description = "发货时间")
    private LocalDateTime deliveryTime;

    @Schema(description = "确认收货时间")
    private LocalDateTime receiveTime;

    @Schema(description = "创建时间")
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @Schema(description = "更新时间")
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
