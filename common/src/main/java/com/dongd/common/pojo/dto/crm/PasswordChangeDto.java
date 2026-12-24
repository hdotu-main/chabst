package com.dongd.common.pojo.dto.crm;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

/**
 * 密码修改DTO
 */
@Data
@Schema(description = "密码修改请求")
public class PasswordChangeDto {

    @NotNull(message = "管理员ID不能为空")
    @Schema(description = "管理员ID")
    private Long adminId;

    @NotBlank(message = "原密码不能为空")
    @Schema(description = "原密码")
    private String oldPassword;

    @NotBlank(message = "新密码不能为空")
    @Pattern(regexp = "^(?=.*[a-zA-Z])(?=.*\\d)[a-zA-Z\\d@$!%*?&]{6,20}$", message = "新密码必须是6-20位，包含字母和数字")
    @Schema(description = "新密码")
    private String newPassword;
}
