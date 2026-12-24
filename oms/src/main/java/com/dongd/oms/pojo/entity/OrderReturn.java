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
 * 订单退货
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
@TableName("order_return")
@Schema(description="订单退货")
public class OrderReturn implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "主键id")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "订单id")
    private Long orderId;

    @Schema(description = "订单编号")
    private String orderSn;

    @Schema(description = "收获地址id 默认为0")
    private Long originId;

    @Schema(description = "会员id")
    private Long memberId;

    @Schema(description = "会员名称")
    private String memberName;

    @Schema(description = "退货人姓名")
    private String returnerName;

    @Schema(description = "退货人电话")
    private String returnerPhone;

    @Schema(description = "退货金额")
    private BigDecimal returnAmount;

    @Schema(description = "商品id")
    private Long productId;

    @Schema(description = "商品名称")
    private String productName;

    @Schema(description = "商品规格")
    private String specs;

    @Schema(description = "商品价格")
    private BigDecimal productPrice;

    @Schema(description = "商品实际价格")
    private BigDecimal productRealPrice;

    @Schema(description = "商品数量")
    private Integer productCount;

    @Schema(description = "商品图片")
    private String cover;

    @Schema(description = "退货原因")
    private String reason;

    @Schema(description = "描述")
    private String description;

    @Schema(description = "收货人姓名")
    private String receiverName;

    @Schema(description = "收货人备注")
    private String receiveNote;

    @Schema(description = "申请状态【0->待处理 1->退货中 2->已完成 3->已拒绝】")
    private Byte status;

    @Schema(description = "处理人id")
    private Long handlerId;

    @Schema(description = "处理人名称")
    private String handlerName;

    @Schema(description = "处理备注")
    private String handleNote;

    @Schema(description = "收货时间")
    private LocalDateTime receiveTime;

    @Schema(description = "处理时间")
    private LocalDateTime handleTime;

    @Schema(description = "创建时间")
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
