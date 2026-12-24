package com.dongd.sms.pojo.entity;

import java.math.BigDecimal;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.IdType;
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
 * 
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
@TableName("points_setting")
@Schema(description="")
public class PointsSetting implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "主键id")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "每一元需要抵扣的积分数量")
    private BigDecimal deductionPerAmount;

    @Schema(description = "每笔订单最高获取的积分数量")
    private BigDecimal maxPercentPerOrder;

    @Schema(description = "使用积分的最小单元")
    private Integer useUnit;

    @Schema(description = "是否可以和优惠券叠加 0-否 1-是")
    private Byte couponOverlay;


}


