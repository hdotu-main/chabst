package com.dongd.crm.pojo.vo;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class StrategyVo {

    @Schema(description = "主键id")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "会员ID")
    private Long memberId;

    @Schema(description = "会员名称")
    private String memberName;

    @Schema(description = "会员头像")
    private String memberAvatar;

    @Schema(description = "标题")
    private String title;

    @Schema(description = "封面")
    private String cover;

    @Schema(description = "点赞次数")
    private Long likeCount;

    @Schema(description = "浏览次数")
    private Long viewCount;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    @Schema(description = "收藏时间")
    private LocalDateTime favoriteTime;

    @JsonIgnore
    private String picSequence;

    @JsonIgnore
    private Long commentCount;

    @JsonIgnore
    private Long favoriteCount;

    @JsonIgnore
    private Long categoryId;

    @JsonIgnore
    private Long productId;
}
