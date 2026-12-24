package com.dongd.oms.pojo.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * 运费计算商品项
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class FreightCalcItem {

    private Long productId;

    private Long freightId;

    /**
     * 单件重量（kg）
     */
    private BigDecimal weight;

    /**
     * 件数
     */
    private Integer quantity;
}
