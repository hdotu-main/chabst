package com.dongd.common.pojo.dto.pms;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class DiscussionDto {

    @Schema(description = "商品id")
    @NotNull(message = "商品id不能为空")
    private Long productId;

    @Schema(description = "层id")
    private Long ownerId;

    @Schema(description = "内容")
    @NotEmpty(message = "内容不能为空")
    private String content;
}
