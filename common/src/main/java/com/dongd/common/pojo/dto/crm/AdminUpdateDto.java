package com.dongd.common.pojo.dto.crm;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 管理员更新DTO
 */
@Data
@Schema(description = "管理员更新请求")
public class AdminUpdateDto {

    @NotNull(message = "ID不能为空")
    @Schema(description = "管理员ID")
    private Long id;

    @Schema(description = "昵称")
    private String nickName;

    @Schema(description = "头像")
    private String icon;

    @Schema(description = "状态：0->禁用；1->启用")
    private Byte status;
}
