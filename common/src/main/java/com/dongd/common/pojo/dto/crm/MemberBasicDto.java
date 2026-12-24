package com.dongd.common.pojo.dto.crm;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class MemberBasicDto {

    @Schema(description = "用户id")
    private Integer id;

    @Schema(description = "昵称")
    private String nickname;

    @Schema(description = "头像")
    private String avatar;

    @Schema(description = "点赞数")
    private Integer likeCount;

    @Schema(description = "攻略文章数")
    private Integer strategyCount;

    @Schema(description = "关注数")
    private Integer followCount;

    @Schema(description = "粉丝数")
    private Integer fanCount;

    @Schema(description = "积分")
    private Integer points;

    @Schema(description = "用户名")
    private String username;

    @Schema(description = "电话号")
    private String phone;

    @Schema(description = "省份")
    private String province;

    @Schema(description = "状态")
    private Integer status;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;
}
