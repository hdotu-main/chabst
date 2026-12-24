package com.dongd.common.pojo.dto.crm;

import com.dongd.common.valid.Insert;
import com.dongd.common.valid.Update;
import com.dongd.common.validator.FlagValidator;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Null;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;

@Data
public class MemberDetailDto {

    @Schema(description = "用户id")
    @Null(message = "用户id必须为null", groups = Insert.class)
    @NotNull(message = "用户id不能为空", groups = Update.class)
    private Integer id;

    @Schema(description = "昵称")
    @NotEmpty(message = "昵称不能为空", groups = Insert.class)
    @Size(min = 1, message = "昵称不能为空")
    private String nickname;

    @Schema(description = "性别 0-保密 1-男 2-女")
    @NotNull(message = "性别不能为空", groups = Insert.class)
    @FlagValidator(value = {"0", "1", "2"}, message = "性别不能为空")
    private Integer gender;

    @Schema(description = "生日")
    private LocalDate birthday;

    @Schema(description = "职业")
    private String job;

    @Schema(description = "简介")
    private String description;
}
