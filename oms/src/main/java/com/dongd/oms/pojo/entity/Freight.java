package com.dongd.oms.pojo.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * <p>
 * 运费模版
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
@TableName("freight")
@Schema(description="运费模版")
public class Freight implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "主键id")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "模版名称")
    private String name;

    @Schema(description = "计费方式：0-按重量 1-按件数")
    private Byte chargeType;

    @Schema(description = "首重（按件计费时为首件数量）")
    private BigDecimal firstWeight;

    @Schema(description = "首费")
    private BigDecimal firstFee;

    @Schema(description = "续重（按件计费时为续件数量）")
    private BigDecimal continueWeight;

    @Schema(description = "续费")
    private BigDecimal continueFee;

    @Schema(description = "满额包邮门槛，null 表示不启用")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal freeThreshold;

    @Schema(description = "满件包邮数量，null 表示不启用")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Integer freeQuantity;

    @Schema(description = "状态：0-停用 1-启用")
    private Byte status;

    @Schema(description = "是否默认模板：0-否 1-是")
    @TableField("is_default")
    private Byte isDefault;

}
