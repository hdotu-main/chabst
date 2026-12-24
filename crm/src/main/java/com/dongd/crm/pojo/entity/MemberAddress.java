package com.dongd.crm.pojo.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.io.Serializable;

/**
 * <p>
 * 会员地址表
 * </p>
 *
 * @author Ascence
 * @since 2026-01-18
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("member_address")
@Schema(description="会员地址表")
public class MemberAddress implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "会员地址id")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "会员id")
    private Long memberId;

    @Schema(description = "会员名称")
    private String memberName;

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
