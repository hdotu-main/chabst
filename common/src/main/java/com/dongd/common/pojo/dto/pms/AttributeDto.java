package com.dongd.common.pojo.dto.pms;

import com.dongd.common.valid.Insert;
import com.dongd.common.validator.FlagValidator;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Null;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.apache.tomcat.util.http.parser.Upgrade;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AttributeDto {

    @Schema(description = "主键id")
    @Null(message = "主键id必须为空", groups = Insert.class)
    @NotNull(message = "主键id不能为空", groups = Upgrade.class)
    private Long id;

    @Schema(description = "名称")
    @NotEmpty(message = "名称不能为空", groups = Insert.class)
    private String name;

    @Schema(description = "属性类型 0-规格 1-参数")
    @FlagValidator(value = {"0", "1"}, message = "属性类型不合法")
    @NotNull(message = "属性类型不能为空", groups = Insert.class)
    private Byte type;

    @Schema(description = "搜索类型 0-需要 1-不需要")
    @FlagValidator(value = {"0", "1", "2"}, message = "搜索类型不合法")
    @NotNull(message = "搜索类型不能为空", groups = Insert.class)
    private Byte searchType;

    @Schema(description = "可选类型 0-需要 1-不需要")
    @FlagValidator(value = {"0", "1", "2"}, message = "可选类型不合法")
    @NotNull(message = "可选类型不能为空", groups = Insert.class)
    private Byte selectType;

    @Schema(description = "可选值 选项用分号隔开")
    private String selectValue;

    @Schema(description = "属性分组ids")
    @NotEmpty(message = "属性分组ids不能为空", groups = Insert.class)
    private List<Long> attributeGroupIds;

    @Schema(description = "分类ids")
    @NotEmpty(message = "分类ids不能为空", groups = Insert.class)
    private List<Long> categoryIds;
}
