package com.dongd.pms.pojo.qo;

import com.dongd.common.pojo.qo.BaseQo;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class ProductReplyQo extends BaseQo {

    @Schema(description = "商品评论id")
    @NotNull(message = "商品评论id不能为空")
    private Long productCommentId;
}
