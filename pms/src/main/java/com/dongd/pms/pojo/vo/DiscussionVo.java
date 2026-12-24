package com.dongd.pms.pojo.vo;

import com.dongd.pms.pojo.entity.Discussion;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class DiscussionVo extends Discussion {

    @Schema(description = "点赞状态")
    private Boolean likeStatus;
}
