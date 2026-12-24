package com.dongd.crm.pojo.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class StrategyReplyVo {

    private Long id;

    private Long memberId;

    private String nickname;

    private String avatar;

    private String targetName;

    private String content;

    private Long likeCount;

    private Boolean isLike;

    private LocalDateTime createTime;

    private Boolean isToComment;
}
