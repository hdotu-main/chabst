package com.dongd.common.pojo.dto.crm;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class RegisterDto {

    @NotBlank(message = "手机号不能为空")
    @Pattern(regexp = "^1[3-9]\\d{9}$", message = "手机号格式不正确")
    private String phone;

    @Size(min = 4, max = 16, message = "用户名长度必须在4-16位之间")
    @NotBlank(message = "用户名不能为空")
    private String username;

    @Size(min = 8, max = 16, message = "密码长度必须在8-16位之间")
    @NotBlank(message = "密码不能为空")
    private String password;

    @Size(min = 6, max = 6, message = "验证码长度错误")
    @NotBlank(message = "远程验证码不能为空")
    @Schema(description = "远程验证码")
    private String code;
}
