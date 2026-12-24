package com.dongd.common.pojo.dto.oms;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class OrderReturnDto {

    // 新建退货时不需要传id，由后端自动生成
    private Long id;

    @NotNull(message = "订单id不能为空")
    @Schema(description = "订单id")
    private Long orderId;

    @NotEmpty(message = "订单编号不能为空")
    @Schema(description = "订单编号")
    private String orderSn;

    @NotNull(message = "收获地址id不能为空")
    @Schema(description = "收获地址id 默认为0")
    private Long originId;

    @NotNull(message = "会员id不能为空")
    @Schema(description = "会员id")
    private Long memberId;

    @NotEmpty(message = "会员名称不能为空")
    @Schema(description = "会员名称")
    private String memberName;

    @NotEmpty(message = "退货人姓名不能为空")
    @Schema(description = "退货人姓名")
    private String returnerName;

    @NotEmpty(message = "退货人电话不能为空")
    @Schema(description = "退货人电话")
    private String returnerPhone;

    @NotNull(message = "退货金额不能为空")
    @Schema(description = "退货金额")
    private BigDecimal returnAmount;

    @NotNull(message = "商品id不能为空")
    @Schema(description = "商品id")
    private Long productId;

    @NotEmpty(message = "商品名称不能为空")
    @Schema(description = "商品名称")
    private String productName;

    @NotEmpty(message = "商品规格不能为空")
    @Schema(description = "商品规格")
    private String specs;

    @NotNull(message = "商品价格不能为空")
    @Schema(description = "商品价格")
    private BigDecimal productPrice;

    @NotNull(message = "商品实际价格不能为空")
    @Schema(description = "商品实际价格")
    private BigDecimal productRealPrice;

    @NotNull(message = "商品数量不能为空")
    @Schema(description = "商品数量")
    private Integer productCount;

    @NotEmpty(message = "商品图片不能为空")
    @Schema(description = "商品图片")
    private String cover;

    @NotEmpty(message = "退货原因不能为空")
    @Schema(description = "退货原因")
    private String reason;

    @Schema(description = "描述")
    private String description;

    private List<String> proofPictures;

    @Schema(description = "申请状态【0->待处理 1->退货中 2->已完成 3->已拒绝】")
    private Byte status;

    @Schema(description = "处理人id")
    private Long handlerId;

    @Schema(description = "处理备注")
    private String handleNote;

    @Schema(description = "处理时间")
    private LocalDateTime handleTime;
}
