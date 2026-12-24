package com.dongd.crm.pojo.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class MemberVo {

    @Schema(description = "用户id")
    private Integer id;

    @Schema(description = "昵称")
    private String nickname;

    @Schema(description = "用户名")
    private String username;

    @Schema(description = "头像")
    private String avatar;

    @Schema(description = "性别")
    private Integer gender;

    @Schema(description = "生日")
    private LocalDate birthday;

    @Schema(description = "职业")
    private String job;

    @Schema(description = "简介")
    private String description;

    @Schema(description = "点赞数")
    private Integer likeCount;

    @Schema(description = "攻略文章数")
    private Integer strategyCount;

    @Schema(description = "关注数")
    private Integer followCount;

    @Schema(description = "粉丝数")
    private Integer fanCount;

    @Schema(description = "积分")
    private BigDecimal points;

    @Schema(description = "是否已关注")
    private Boolean followStatus;

    @Schema(description = "是否为粉丝")
    private Boolean fanStatus;
}
