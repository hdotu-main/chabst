package com.dongd.common.pojo.dto.sms;

import com.dongd.common.valid.Insert;
import com.dongd.common.valid.Update;
import com.dongd.common.validator.FlagValidator;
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
public class PointsSettingDto {

    @Null(message = "id不能为空", groups = Insert.class)
    @NotNull(message = "id不能为空", groups = Update.class)
    @Schema(description = "主键id")
    private Long id;

    @Schema(description = "每一元需要抵扣的积分数量")
    @NotNull(message = "每一元需要抵扣的积分数量不能为空", groups = Insert.class)
    private BigDecimal deductionPerAmount;

    @Schema(description = "每笔订单最高获取的积分数量")
    @NotNull(message = "每笔订单最高获取的积分数量不能为空", groups = Insert.class)
    private BigDecimal maxPercentPerOrder;

    @Schema(description = "使用积分的最小单元")
    @NotNull(message = "使用积分的最小单元不能为空", groups = Insert.class)
    private Integer useUnit;

    @Schema(description = "是否可以和优惠券叠加 0-否 1-是")
    @FlagValidator(value = {"0", "1"}, message = "是否可以和优惠券叠加只能为0或1")
    @NotNull(message = "是否可以和优惠券叠加不能为空", groups = Insert.class)
    private Byte couponOverlay;
}
