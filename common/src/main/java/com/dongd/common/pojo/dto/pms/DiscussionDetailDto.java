package com.dongd.common.pojo.dto.pms;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class DiscussionDetailDto {

    @Schema(description = "主键id")
    @TableId(value = "id", type = IdType.INPUT)
    private Long id;

    @Schema(description = "会员id")
    private Long memberId;

    @Schema(description = "会员名称")
    private String memberName;

    @Schema(description = "会员头像")
    private String memberAvatar;

    @Schema(description = "商品id")
    private Long productId;

    @Schema(description = "讨论层级 0-题主 1-回复")
    private Integer level;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    @Schema(description = "层id")
    private Long ownerId;

    @Schema(description = "回复数")
    private Integer replyCount;

    @Schema(description = "点赞数")
    private Integer likeCount;

    @Schema(description = "讨论内容")
    private String content;
}
