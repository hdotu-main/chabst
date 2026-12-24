package com.dongd.oms.service;

import com.dongd.common.pojo.dto.oms.PaymentCreateDto;
import com.dongd.common.util.Result;
import com.dongd.oms.pojo.vo.PaymentStatusVo;
import com.dongd.oms.pojo.vo.PaymentVo;

/**
 * 支付服务
 */
public interface IPaymentService {

    /**
     * 创建支付单，返回支付宝表单或微信支付链接
     */
    Result<PaymentVo> createPayment(PaymentCreateDto dto, String clientIp);

    /**
     * 查询支付状态，待支付时会向支付渠道主动查询并同步订单状态
     */
    Result<PaymentStatusVo> getPaymentStatus(Long orderId, Byte payType);
}
