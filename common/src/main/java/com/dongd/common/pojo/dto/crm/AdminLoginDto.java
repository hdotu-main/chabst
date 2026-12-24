package com.dongd.common.pojo.dto.crm;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 管理员登录DTO
 */
@Data
@Schema(description = "管理员登录请求")
public class AdminLoginDto {

    @NotBlank(message = "用户名不能为空")
    @Schema(description = "用户名")
    private String username;

    @NotBlank(message = "密码不能为空")
    @Schema(description = "密码")
    private String password;

    @NotBlank(message = "验证码密钥不能为空")
    @Schema(description = "验证码密钥")
    private String secret;

    @Size(min = 4, max = 4, message = "验证码必须是4位")
    @Schema(description = "图形验证码")
    private String captcha;
}
