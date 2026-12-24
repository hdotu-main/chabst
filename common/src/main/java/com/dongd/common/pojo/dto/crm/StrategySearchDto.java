package com.dongd.common.pojo.dto.crm;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class StrategySearchDto {

    @Schema(description = "主键id")
    private Long id;

    @Schema(description = "会员名称")
    private String memberName;

    @Schema(description = "会员头像")
    private String memberAvatar;

    @Schema(description = "分类ID")
    private Long categoryId;

    @Schema(description = "标题")
    private String title;

    @Schema(description = "内容")
    private String content;

    @Schema(description = "封面")
    private String cover;

    @Schema(description = "点赞次数")
    private Long likeCount;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;
}
