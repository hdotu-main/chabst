package com.dongd.crm.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class MemberDetailVo {

    private Long id;

    private String username;

    private String phone;

    private String nickname;

    private String avatar;

    private Integer gender;

    private LocalDate birthday;

    private String job;

    private String description;

    private String province;

    private Integer status;

    private LocalDateTime createTime;

    private Long likeCount;

    private Long followCount;

    private Long fanCount;

    private Long strategyCount;
}
