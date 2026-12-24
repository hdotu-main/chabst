package com.dongd.common.pojo.dto.crm;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class LoginInfoDto {

    private String username;

    @NotBlank
    private String password;

    @NotBlank
    @Schema(description = "鉴权密钥")
    private String secret;

    @Size(min = 4, max = 4)
    private String captcha;
}
