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

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class BrandDto {

    @Schema(description = "主键id")
    @Null(message = "id必须为空", groups = Insert.class)
    @NotNull(message = "id不能为空", groups = Update.class)
    private Long id;

    @Schema(description = "名称")
    @NotEmpty(message = "名称不能为空", groups = Insert.class)
    private String name;

    @Schema(description = "品牌故事")
    @NotEmpty(message = "品牌故事不能为空", groups = Insert.class)
    private String brandStory;

    @Schema(description = "logo")
    @NotEmpty(message = "logo不能为空", groups = Insert.class)
    private String logo;

    @Schema(description = "显示状态 0-不显示 1-显示")
    @FlagValidator(value = {"0", "1"}, message = "状态只能为0或1")
    private Byte status;

    @Schema(description = "关联的分类")
    private List<Long> categoryIds;
}
