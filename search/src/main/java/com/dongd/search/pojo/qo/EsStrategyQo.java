package com.dongd.search.pojo.qo;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

@Data
public class EsStrategyQo {

    @Min(value = 1, message = "当前页不能小于1")
    @Schema(description = "当前页，默认1")
    private Integer current;

    @Min(value = 1, message = "每页数量不能小于1")
    @Schema(description = "每页数量，默认10")
    private Integer size;

    @Schema(description = "分类ID")
    private Long categoryId;

    @Schema(description = "关键字")
    @NotEmpty(message = "标题不能为空")
    private String keyword;
}
