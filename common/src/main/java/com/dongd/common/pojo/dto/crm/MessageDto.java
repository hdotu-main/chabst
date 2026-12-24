package com.dongd.common.pojo.dto.crm;

import com.dongd.common.pojo.enums.ActionTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class MessageDto {

    @Schema(description = "用户id")
    private Long memberId;

    @Schema(description = "用户昵称")
    private String memberName;

    @Schema(description = "用户头像")
    private String memberAvatar;

    @Schema(description = "评论回复内容")
    private String content;

    @Schema(description = "标题或者评论回复内容")
    private String target;

    @Schema(description = "行为类型")
    private ActionTypeEnum type;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    @Schema(description = "关联攻略id")
    private Long strategyId;

    @Schema(description = "关联攻略标题")
    private String title;

    @Schema(description = "关联攻略封面")
    private String cover;

    @Schema(description = "关联评论id")
    private Long commentId;

    @Schema(description = "关联回复id")
    private Long replyId;
}
