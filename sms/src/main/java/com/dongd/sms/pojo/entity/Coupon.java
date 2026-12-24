package com.dongd.sms.pojo.entity;

import java.math.BigDecimal;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.IdType;
import java.time.LocalDateTime;
import com.baomidou.mybatisplus.annotation.TableId;
import java.io.Serializable;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

/**
 * <p>
 * 优惠券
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
@TableName("coupon")
@Schema(description="优惠券")
public class Coupon implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "主键id")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "优惠券名称")
    private String name;

    @Schema(description = "优惠券类型 0-全场赠券 1-会员赠券 2-购物赠券 3-注册赠券")
    private Byte type;

    @Schema(description = "优惠券数量")
    private Integer count;

    @Schema(description = "优惠券面额")
    private BigDecimal amount;

    @Schema(description = "领取限制")
    private Integer collectLimit;

    @Schema(description = "使用范围 0-全场 1-指定分类 2-指定商品")
    private Byte useScope;

    @Schema(description = "使用门槛金额")
    private BigDecimal useThreshold;

    @Schema(description = "已发布数量")
    private Integer publishedCount;

    @Schema(description = "领取过的数量")
    private Integer collectedCount;

    @Schema(description = "已使用的数量")
    private Integer usedCount;

    @Schema(description = "领取时间")
    private LocalDateTime collectTime;

    @Schema(description = "开始时间")
    private LocalDateTime beginTime;

    @Schema(description = "结束时间")
    private LocalDateTime endTime;


}
