package com.dongd.crm.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class MemberBasicVo {

    private Long id;

    private String nickname;

    private String avatar;

    private Integer status;

    private Long likeCount;

    private Long followCount;

    private Long fanCount;

    private Long strategyCount;

    private Integer points;
}
