package com.dongd.common.pojo.dto.pms;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ProductReplyDto {

    @NotNull(message = "商品评价id不能为空")
    @Schema(description = "商品评价id")
    private Long productCommentId;

    @Schema(description = "回复内容")
    @NotEmpty(message = "回复内容不能为空")
    private String content;
}
