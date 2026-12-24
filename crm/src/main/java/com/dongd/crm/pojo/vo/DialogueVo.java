package com.dongd.crm.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DialogueVo {

    private Long id;

    private Long targetId;

    private String nickname;

    private String avatar;

    private String content;

    private LocalDateTime createTime;

    private Long unreadCount;
}