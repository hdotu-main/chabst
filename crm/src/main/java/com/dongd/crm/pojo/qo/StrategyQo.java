package com.dongd.crm.pojo.qo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class StrategyQo {

    private Long lastStrategyId;

    private Long memberId;

    private List<Long> categoryIds;

    private Byte status;

    private LocalDateTime createTime;

    private Integer rollPageSize;

    private Long random;

    private Long productId;

    private Integer limit;
}
