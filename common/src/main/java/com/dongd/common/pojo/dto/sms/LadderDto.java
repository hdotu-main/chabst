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
public class LadderDto {

    @Schema(description = "主键id")
    @Null(message = "id必须为空", groups = Insert.class)
    @NotNull(message = "id必须不为空", groups = Update.class)
    private Long id;

    @Schema(description = "商品id")
    private Long productId;

    @Schema(description = "满足数量")
    @NotNull(message = "满足数量必须不为空", groups = Insert.class)
    private Integer productCount;

    @Schema(description = "折扣")
    @NotNull(message = "折扣必须不为空", groups = Insert.class)
    private BigDecimal discount;

    @Schema(description = "价格")
    @NotNull(message = "价格必须不为空", groups = Insert.class)
    private BigDecimal price;
}
