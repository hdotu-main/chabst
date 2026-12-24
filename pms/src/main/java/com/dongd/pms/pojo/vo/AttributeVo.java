package com.dongd.pms.pojo.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AttributeVo {

    @Schema(description = "主键id")
    private Long id;

    @Schema(description = "名称")
    private String name;

    @Schema(description = "属性分组id")
    private Long attributeGroupId;
}
