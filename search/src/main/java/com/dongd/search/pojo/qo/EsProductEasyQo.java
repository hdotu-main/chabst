package com.dongd.search.pojo.qo;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class EsProductEasyQo {

    @Schema(description = "关键字")
    @Size(min = 1, message = "关键字不能为空")
    private String keyword;

    @Schema(description = "当前页码")
    @NotNull(message = "当前页码不能为空")
    @Min(value = 1, message = "当前页码不能小于1")
    private Integer current;
}
