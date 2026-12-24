package com.dongd.oms.pojo.vo;

import lombok.Data;

/**
 * 用户订单各状态数量统计
 */
@Data
public class OrderStatusCountVo {

    /**
     * 待付款数量
     */
    private Long pendingPayment = 0L;

    /**
     * 待发货数量
     */
    private Long pendingShipment = 0L;

    /**
     * 已发货数量
     */
    private Long shipped = 0L;
}
