package com.dongd.common.pojo.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum ActionTypeEnum {

    LIKE_STRATEGY(1, "${nickname}点赞了您的攻略: ${}"),
    LIKE_COMMENT(2, "${nickname}点赞了您的评论: ${}"),
    LIKE_REPLY(3, "${nickname}点赞了你的回复: ${}"),
    LIKE_DISCUSSION(5, "${nickname}点赞了你的讨论: ${}"),
    COMMENT_STRATEGY(6, "${nickname}评论了您的攻略: ${}"),
    COMMENT_DISCUSSION(7, "${nickname}向您求助: ${}"),
    REPLY_COMMENT(8, "${nickname}回复了您的评论: ${}"),
    FOLLOW(9, "${nickname}关注了您");

    @JsonValue
    @EnumValue
    private Integer code;
    private String name;
}
