package com.dongd.pms.pojo.qo;

import com.dongd.common.pojo.qo.BaseQo;
import com.dongd.common.validator.FlagValidator;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class ProductQo extends BaseQo {

    @Schema(description = "商品编号")
    @Size(min = 1, message = "商品编号不能为空")
    private String productSn;

    @Schema(description = "商品分类id")
    private Long categoryId;

    @Schema(description = "商品品牌id")
    private Long brandId;

    @Schema(description = "商品名称")
    @Size(min = 1, message = "商品名称不能为空")
    private String name;

    @Schema(description = "商品状态：0-下架，1-上架")
    @FlagValidator(value = {"0", "1"}, message = "商品状态只能为0或1")
    private Byte status;
}
