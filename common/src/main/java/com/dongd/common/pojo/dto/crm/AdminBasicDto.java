package com.dongd.common.pojo.dto.crm;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 管理员基本信息DTO
 */
@Data
@Schema(description = "管理员基本信息")
public class AdminBasicDto {

    @Schema(description = "主键ID")
    private Long id;

    @Schema(description = "用户名")
    private String username;

    @Schema(description = "昵称")
    private String nickName;

    @Schema(description = "头像")
    private String icon;

    @Schema(description = "状态：0->禁用；1->启用")
    private Byte status;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    @Schema(description = "最后登录时间")
    private LocalDateTime lastLoginTime;
}
