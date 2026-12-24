package com.dongd.common.pojo.dto.pms;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class ProductSmsDto {

    private Long id;

    private BigDecimal promotionPrice;

    private Integer promotionLimit;

    private Integer promotionType;

    private LocalDateTime promotionStartTime;

    private LocalDateTime promotionEndTime;
}
