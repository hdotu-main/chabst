package com.dongd.crm.pojo.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class StrategyCommentVo {

    private Long id;

    private Long memberId;

    private String memberName;

    private String memberAvatar;

    private String content;

    private Long likeCount;

    private Boolean isLike;

    private LocalDateTime createTime;

    private Long replyCount;
}
