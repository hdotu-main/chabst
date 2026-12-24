package com.dongd.pms.pojo.vo;

import com.dongd.common.pojo.dto.pms.ProductBasicDto;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
public class ProductHistoryVo extends ProductBasicDto {

    /** 商品封面 */
    private String cover;

    /** 商品价格 */
    private BigDecimal price;

    private LocalDateTime viewTime;
}
