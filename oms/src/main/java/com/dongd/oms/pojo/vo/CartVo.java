package com.dongd.oms.pojo.vo;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class CartVo {

    @Schema(description = "主键id")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "商品sku id")
    private Long skuId;

    @Schema(description = "商品sku编号")
    private String skuCode;

    @Schema(description = "商品id")
    private Long productId;

    @Schema(description = "商品编号")
    private String productSn;

    @Schema(description = "商品名称")
    private String productName;

    @Schema(description = "商品规格")
    private String specs;

    @Schema(description = "商品数量")
    private Integer quantity;

    @Schema(description = "商品价格")
    private BigDecimal amount;

    @Schema(description = "商品图片")
    private String cover;

    @Schema(description = "运费金额（预估，结算时重新计算）")
    private BigDecimal freightAmount;
}
