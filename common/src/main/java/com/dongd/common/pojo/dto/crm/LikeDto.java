package com.dongd.common.pojo.dto.crm;

import com.dongd.common.pojo.enums.LikeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class LikeDto {

    @NotNull
    @Schema(description = "攻略或讨论id")
    private Long id;

    @NotNull
    @Schema(description = "点赞对象类型")
    private LikeEnum likeType;

    @NotNull
    @Schema(description = "作者用户id")
    private Long targetId;

    @NotNull
    @Schema(description = "分类id")
    private Long categoryId;
}
