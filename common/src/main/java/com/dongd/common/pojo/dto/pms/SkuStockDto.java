package com.dongd.common.pojo.dto.pms;

import com.dongd.common.valid.Insert;
import com.dongd.common.valid.Update;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Null;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SkuStockDto {

    @Schema(description = "主键id")
    @Null(message = "id必须为空", groups = Insert.class)
    @NotNull(message = "id不能为空", groups = Update.class)
    private Long id;

    @Schema(description = "商品sku编码")
    @NotEmpty(message = "skuCode不能为空", groups = Insert.class)
    private String skuCode;

    @Schema(description = "商品id")
    private Long productId;

    @Schema(description = "商品价格")
    @NotNull(message = "price不能为空", groups = Insert.class)
    private BigDecimal price;

    @Schema(description = "商品库存")
    private Integer stock;

    @Schema(description = "商品库存预警值")
    private Integer lowStock;

    @Schema(description = "商品锁定库存")
    private Integer lockStock;

    @Schema(description = "商品图片")
    @NotEmpty(message = "picture不能为空", groups = Insert.class)
    private String picture;

    @Schema(description = "商品促销价格")
    private BigDecimal promotionPrice;

    @Schema(description = "商品销售属性")
    @NotEmpty(message = "saleValue不能为空", groups = Insert.class)
    private String saleValue;
}
