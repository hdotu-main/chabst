package com.dongd.common.pojo.dto.sms;

import com.dongd.common.valid.Insert;
import com.dongd.common.valid.Update;
import com.dongd.common.validator.FlagValidator;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Null;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class FlashPromotionDto {

    @Schema(description = "主键id")
    @Null(message = "id必须为空", groups = Insert.class)
    @NotNull(message = "id不能为空", groups = Update.class)
    private Long id;

    @Schema(description = "活动标题")
    @NotEmpty(message = "活动标题不能为空", groups = Insert.class)
    private String title;

    @Schema(description = "活动状态 0-禁用 1-启用")
    @FlagValidator(value = {"0", "1"}, message = "活动状态只能为0或1")
    private Byte status;

    @Schema(description = "开始日期")
    @NotNull(message = "开始日期不能为空", groups = Insert.class)
    private LocalDate startDate;

    @Schema(description = "结束日期")
    @NotNull(message = "结束日期不能为空", groups = Insert.class)
    private LocalDate endDate;
}
