package com.dongd.search.pojo.qo;

import com.dongd.common.validator.FlagValidator;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class EsMemberQo {

    @Min(value = 1, message = "当前页不能小于1")
    @Schema(description = "当前页，默认1")
    private Integer current;

    @Schema(description = "排序 0-按粉丝数 1-按点赞数 2-按文章数")
    @FlagValidator(value = {"0", "1", "2"}, message = "排序参数错误")
    private Integer sort;

    @NotEmpty(message = "昵称不能为空")
    @Schema(description = "昵称")
    private String keyword;
}
