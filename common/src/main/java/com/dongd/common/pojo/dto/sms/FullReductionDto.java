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
public class FullReductionDto {

    @Schema(description = "主键id")
    @Null(message = "id必须为空", groups = Insert.class)
    @NotNull(message = "id必须不为空", groups = Update.class)
    private Long id;

    @Schema(description = "商品id")
    private Long productId;

    @Schema(description = "满价格")
    @NotNull(message = "满价格必须不为空", groups = Insert.class)
    private BigDecimal fullPrice;

    @Schema(description = "减价格")
    @NotNull(message = "减价格必须不为空", groups = Insert.class)
    private BigDecimal reducePrice;
}
