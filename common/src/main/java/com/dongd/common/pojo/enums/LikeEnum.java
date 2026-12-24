package com.dongd.common.pojo.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum LikeEnum {

    STRATEGY(1,"攻略"),

    STRATEGY_COMMENT(2,"攻略评论"),

    STRATEGY_REPLY(3,"攻略回复"),

    DISCUSSION(4,"讨论"),

    DISCUSSION_REPLY(5,"讨论回复");

    @EnumValue
    @JsonValue
    private Integer code;

    private String name;

    @JsonCreator
    public static LikeEnum fromCode(Integer code) {
        if (code == null) {
            return null;
        }
        for (LikeEnum likeEnum : LikeEnum.values()) {
            if (likeEnum.code.equals(code)) {
                return likeEnum;
            }
        }
        throw new IllegalArgumentException("Unknown LikeEnum code: " + code);
    }
}
