package com.dongd.common.pojo.dto.crm;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ResetPwDto {

    @NotBlank(message = "手机号不能为空")
    @Pattern(regexp = "^1[3-9]\\d{9}$", message = "手机号格式不正确")
    private String phone;

    @NotBlank(message = "新密码不能为空")
    @Size(min = 8, max = 16, message = "密码长度必须在8-16位之间")
    private String password;

    @Size(min = 6, max = 6, message = "验证码长度错误")
    @NotBlank(message = "远程验证码不能为空")
    @Schema(description = "远程验证码")
    private String code;
}
