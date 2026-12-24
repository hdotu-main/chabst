package com.dongd.crm.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ChatVo {

    private Long id;

    private Long memberId;

    private String content;

    private LocalDateTime createTime;
}
