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

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class FlashPromotionSessionDto {

    @Schema(description = "主键id")
    @Null(message = "id必须为空", groups = Insert.class)
    @NotNull(message = "id不能为空", groups = Update.class)
    private Long id;

    @Schema(description = "场次名称")
    @NotEmpty(message = "场次名称不能为空", groups = Insert.class)
    private String name;

    @Schema(description = "场次状态 0-禁用 1-启用")
    @FlagValidator(value = {"0", "1"}, message = "状态值只能为0或1")
    @NotNull(message = "状态不能为空", groups = Insert.class)
    private Byte status;

    @Schema(description = "开始时间")
    @NotNull(message = "开始时间不能为空", groups = Insert.class)
    private LocalDateTime startTime;

    @Schema(description = "结束时间")
    @NotNull(message = "结束时间不能为空", groups = Insert.class)
    private LocalDateTime endTime;
}
