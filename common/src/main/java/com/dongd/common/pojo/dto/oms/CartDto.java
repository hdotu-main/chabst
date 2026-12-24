package com.dongd.common.pojo.dto.oms;

import com.dongd.common.valid.Insert;
import com.dongd.common.valid.Update;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Null;
import lombok.Data;

@Data
public class CartDto {

    @Null(message = "主键id必须为null", groups = Insert.class)
    @NotNull(message = "主键id不能为空", groups = Update.class)
    @Schema(description = "主键id")
    private Long id;

    @NotNull(message = "商品sku id不能为空", groups = {Insert.class, Update.class})
    @Schema(description = "商品sku id")
    private Long skuId;

    @NotNull(message = "商品sku编号不能为空", groups = {Insert.class, Update.class})
    @Schema(description = "商品sku编号")
    private String skuCode;

    @NotNull(message = "商品id不能为空", groups = Insert.class)
    @Schema(description = "商品id")
    private Long productId;

    @NotEmpty(message = "商品规格不能为空", groups = {Insert.class, Update.class})
    @Schema(description = "商品规格")
    private String specs;

    @NotNull(message = "商品数量不能为空", groups = Insert.class)
    @Schema(description = "商品数量")
    private Integer quantity;
}
