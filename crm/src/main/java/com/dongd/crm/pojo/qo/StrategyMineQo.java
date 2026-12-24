package com.dongd.crm.pojo.qo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 我的攻略滚动分页查询条件
 */
@Data
public class StrategyMineQo {

    /** 用户ID */
    private Long memberId;

    /** 排序方式：time-按发布时间，like-按点赞数 */
    private String sortType;

    /** 排序方向：desc-倒序，asc-正序 */
    private String order;

    /** 上一页最后一条的创建时间（按时间排序时使用） */
    private LocalDateTime lastCreateTime;

    /** 上一页最后一条的点赞数（按点赞排序时使用） */
    private Long lastLikeCount;

    /** 上一页最后一条的攻略ID */
    private Long lastId;

    /** 每页条数 */
    private Integer limit;
}
