package com.dongd.common.pojo.dto.sms;

import com.dongd.common.valid.Insert;
import com.dongd.common.valid.Update;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Null;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class FlashProductRelationDto {

    @Schema(description = "主键id")
    @Null(message = "id必须为空", groups = Insert.class)
    @NotNull(message = "id不能为空", groups = Update.class)
    private Long id;

    @Schema(description = "秒杀活动id")
    @NotNull(message = "秒杀活动id不能为空", groups = Insert.class)
    private Long flashPromotionId;

    @Schema(description = "秒杀场次id")
    @NotNull(message = "秒杀场次id不能为空", groups = Insert.class)
    private Long flashPromotionSessionId;

    @Schema(description = "商品id")
    @NotNull(message = "商品id不能为空", groups = Insert.class)
    private Long productId;

    @Schema(description = "秒杀价格")
    @NotNull(message = "秒杀价格不能为空", groups = Insert.class)
    private BigDecimal flashPromotionPrice;

    @Schema(description = "限购数量")
    @NotNull(message = "限购数量不能为空", groups = Insert.class)
    private Integer flashPromotionLimit;
}
