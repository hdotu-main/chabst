package com.dongd.pms.pojo.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class BrandVo {

    @Schema(description = "主键id")
    private Long id;

    @Schema(description = "名称")
    private String name;

    @Schema(description = "logo")
    private String logo;

    @Schema(description = "显示状态 0-不显示 1-显示")
    private Byte status;
}
