package com.dongd.common.pojo.dto.oms;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
public class FreightDto {

    @Schema(description = "主键id")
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
    private BigDecimal freeThreshold;

    @Schema(description = "满件包邮数量，null 表示不启用")
    private Integer freeQuantity;

    @Schema(description = "状态：0-停用 1-启用")
    private Byte status;

    @Schema(description = "是否默认模板：0-否 1-是")
    private Byte isDefault;

    @Valid
    @Schema(description = "地区运费规则")
    private List<FreightRegionDto> regions;
}
