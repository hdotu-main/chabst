package com.dongd.common.pojo.dto.oms;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class FreightRegionDto {

    @Schema(description = "主键id")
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

    @Schema(description = "地区独立满额包邮门槛，null 表示沿用模板门槛")
    private BigDecimal freeThreshold;
}
