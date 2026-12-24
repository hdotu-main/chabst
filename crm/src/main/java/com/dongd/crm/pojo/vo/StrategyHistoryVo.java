package com.dongd.crm.pojo.vo;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
public class StrategyHistoryVo extends StrategyVo {

    private LocalDateTime viewTime;
}
