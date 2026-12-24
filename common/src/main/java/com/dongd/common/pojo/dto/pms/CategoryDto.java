package com.dongd.common.pojo.dto.pms;

import com.dongd.common.valid.Insert;
import com.dongd.common.valid.Update;
import com.dongd.common.validator.FlagValidator;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Null;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CategoryDto {

    @Schema(description = "主键id")
    @Null(message = "id必须为空", groups = Insert.class)
    @NotNull(message = "id不能为空", groups = Update.class)
    private Long id;

    @Schema(description = "父级id")
    @NotNull(message = "父级id不能为空", groups = Insert.class)
    private Long parentId;

    @Schema(description = "名称")
    @NotEmpty(message = "名称不能为空", groups = Insert.class)
    private String name;

    @Schema(description = "商品单位")
    @NotEmpty(message = "商品单位不能为空", groups = Insert.class)
    private String productUnit;

    @Schema(description = "导航状态 0-不显示 1-显示")
    @NotNull(message = "导航状态不能为空", groups = Insert.class)
    @FlagValidator(value = {"0", "1"}, message = "导航状态只能是0或1")
    private Byte navigationStatus;

    @Schema(description = "显示状态 0-不显示 1-显示")
    @NotNull(message = "显示状态不能为空", groups = Insert.class)
    @FlagValidator(value = {"0", "1"}, message = "显示状态只能是0或1")
    private Byte status;
}
