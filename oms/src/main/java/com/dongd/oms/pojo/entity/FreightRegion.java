package com.dongd.oms.pojo.entity;

import com.baomidou.mybatisplus.annotation.IdType;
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
 * 运费模板地区规则
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("freight_region")
@Schema(description = "运费模板地区规则")
public class FreightRegion implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "主键id")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "运费模板id")
    private Long freightId;

    @Schema(description = "省份")
    private String province;

    @Schema(description = "城市，为空表示全省")
    private String city;

    @Schema(description = "首费加价")
    private BigDecimal firstFeeAdd;

    @Schema(description = "续费加价")
    private BigDecimal continueFeeAdd;

    @Schema(description = "是否可配送：0-不可配送 1-可配送")
    private Byte deliverable;

    @Schema(description = "地区独立满额包邮门槛")
    private BigDecimal freeThreshold;
}
