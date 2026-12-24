package com.dongd.pms.pojo.qo;

import com.dongd.common.pojo.qo.BaseQo;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class ProductCommentQo extends BaseQo {

    @Schema(description = "商品id")
    @NotNull(message = "商品id不能为空")
    private Long productId;

    @Schema(description = "商品评分 1-5")
    private Integer star;

    @Schema(description = "状态 0-不展示 1-展示")
    private Byte status;
}
