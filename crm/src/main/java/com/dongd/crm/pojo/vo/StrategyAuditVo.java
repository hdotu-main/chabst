package com.dongd.crm.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class StrategyAuditVo {

    /** 状态 0:通过 1:违规 2:审核中 3:编辑中 */
    private Integer status;

    /** 违规原因 0:标题违规 1:封面/图片违规 2:正文违规 */
    private Integer violationReason;
}
