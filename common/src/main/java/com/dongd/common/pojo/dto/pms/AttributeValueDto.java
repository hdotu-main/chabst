package com.dongd.common.pojo.dto.pms;

import com.dongd.common.valid.Insert;
import com.dongd.common.valid.Update;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Null;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AttributeValueDto {

    @Schema(description = "主键id")
    @Null(message = "id必须为空", groups = Insert.class)
    @NotNull(message = "id必须不为空", groups = Update.class)
    private Long id;

    @Schema(description = "商品id")
    private Long productId;

    @Schema(description = "商品属性id")
    private Long attributeId;

    @Schema(description = "属性名")
    private String attributeName;

    @Schema(description = "属性值")
    private String attributeValue;
}
