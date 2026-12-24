package com.dongd.crm.pojo.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * <p>
 * 攻略
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("strategy")
@Schema(description="攻略")
public class Strategy implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "主键id")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "会员ID")
    private Long memberId;

    @Schema(description = "会员名称")
    private String memberName;

    @Schema(description = "会员头像")
    private String memberAvatar;

    @Schema(description = "分类ID")
    private Long categoryId;

    @Schema(description = "商品ID")
    private Long productId;

    @Schema(description = "话题id")
    private Long topicId;

    @Schema(description = "话题名称")
    private String topicName;

    @Schema(description = "标题")
    private String title;

    @Schema(description = "内容")
    private String content;

    @Schema(description = "点赞次数")
    private Long likeCount;

    @Schema(description = "评论次数")
    private Long commentCount;

    @Schema(description = "收藏次数")
    private Long favoriteCount;

    @Schema(description = "状态 0:通过 1:违规 2:审核中 3:编辑中")
    private Integer status;

    @Schema(description = "违规原因 0:标题违规 1:封面/图片违规 2:正文违规")
    private Integer violationReason;

    @Schema(description = "创建时间")
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @Schema(description = "图片顺序 图片id用,连接")
    private String picSequence;
}
