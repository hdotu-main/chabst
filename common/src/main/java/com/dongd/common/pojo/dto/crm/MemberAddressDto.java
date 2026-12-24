package com.dongd.common.pojo.dto.crm;

import com.dongd.common.valid.Insert;
import com.dongd.common.valid.Update;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Null;
import lombok.Data;

@Data
public class MemberAddressDto {

    @Null(message = "地址id必须为空", groups = Insert.class)
    @NotNull(message = "地址id不能为空", groups = Update.class)
    @Schema(description = "会员地址id")
    private Long id;

    @Schema(description = "会员id")
    private Long userId;

    @Schema(description = "会员名称")
    private String userName;

    @Schema(description = "会员手机号码")
    private String phone;

    @Schema(description = "会员邮编")
    private String postCode;

    @Schema(description = "会员所在省份")
    private String province;

    @Schema(description = "会员所在城市")
    private String city;

    @Schema(description = "会员所在区/县")
    private String region;

    @Schema(description = "会员详细地址")
    private String detailAddress;

    @Schema(description = "会员默认地址状态 0-否 1-是")
    private Integer defaultStatus;
}
