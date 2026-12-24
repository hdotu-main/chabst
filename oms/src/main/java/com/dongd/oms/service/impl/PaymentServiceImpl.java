package com.dongd.oms.service.impl;

import cn.hutool.core.util.StrUtil;
import com.dongd.common.pojo.dto.oms.PaymentCreateDto;
import com.dongd.common.util.Result;
import com.dongd.common.util.UserHolder;
import com.dongd.oms.pojo.entity.Order;
import com.dongd.oms.pojo.entity.OrderItem;
import com.dongd.oms.pojo.vo.PaymentStatusVo;
import com.dongd.oms.pojo.vo.PaymentVo;
import com.dongd.oms.service.AlipayService;
import com.dongd.oms.service.IOrderItemService;
import com.dongd.oms.service.IOrderService;
import com.dongd.oms.service.IPaymentService;
import com.dongd.oms.service.WeChatPayService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

/**
 * 支付服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentServiceImpl implements IPaymentService {

    private final IOrderService orderService;
    private final IOrderItemService orderItemService;
    private final AlipayService alipayService;
    private final WeChatPayService weChatPayService;

    @Override
    public Result<PaymentVo> createPayment(PaymentCreateDto dto, String clientIp) {
        if (dto == null || dto.getOrderId() == null) {
            return Result.error("订单ID不能为空");
        }
        Byte payType = dto.getPayType();
        if (payType == null || (payType != 1 && payType != 2)) {
            return Result.error("不支持的支付方式");
        }
        Order order = orderService.getById(dto.getOrderId());
        if (order == null) {
            return Result.error("订单不存在");
        }
        if (!order.getMemberId().equals(UserHolder.getUserId())) {
            return Result.error("订单不是你的");
        }
        if (order.getStatus() == null || order.getStatus() != 0) {
            return Result.error("订单状态不允许支付");
        }
        BigDecimal payAmount = order.getPayAmount() != null ? order.getPayAmount() : order.getTotalAmount();
        if (payAmount == null || payAmount.compareTo(BigDecimal.ZERO) <= 0) {
            return Result.error("订单金额异常");
        }

        PaymentVo vo = new PaymentVo();
        vo.setOrderId(order.getId());
        vo.setOrderSn(order.getOrderSn());
        vo.setPayType(payType);
        vo.setPayAmount(payAmount);
        try {
            if (payType == 1) {
                boolean mobile = !"PC".equalsIgnoreCase(StrUtil.trim(dto.getScene()));
                String payForm = alipayService.createPayForm(order, mobile);
                vo.setPayForm(payForm);
            } else {
                String h5Url = weChatPayService.h5Pay(
                        order.getOrderSn(),
                        payAmount,
                        buildDescription(order),
                        clientIp
                );
                vo.setPayUrl(h5Url);
            }
        } catch (Exception e) {
            log.error("创建支付失败: orderSn={}, payType={}, error={}", order.getOrderSn(), payType, e.getMessage(), e);
            return Result.error(e.getMessage() != null ? e.getMessage() : "创建支付失败");
        }
        return Result.success(vo);
    }

    @Override
    public Result<PaymentStatusVo> getPaymentStatus(Long orderId, Byte payType) {
        if (orderId == null) {
            return Result.error("订单ID不能为空");
        }
        Order order = orderService.getById(orderId);
        if (order == null) {
            return Result.error("订单不存在");
        }
        if (!order.getMemberId().equals(UserHolder.getUserId())) {
            return Result.error("订单不是你的");
        }
        String tradeStatus = null;
        if (order.getStatus() != null && order.getStatus() == 0 && payType != null) {
            try {
                if (payType == 1) {
                    tradeStatus = alipayService.query(order.getOrderSn(), null);
                } else if (payType == 2) {
                    tradeStatus = weChatPayService.queryOrder(order.getOrderSn());
                }
            } catch (Exception e) {
                log.warn("主动查询支付状态失败: orderSn={}, payType={}, error={}", order.getOrderSn(), payType, e.getMessage());
            }
            order = orderService.getById(orderId);
        }
        PaymentStatusVo vo = new PaymentStatusVo();
        vo.setOrderId(order.getId());
        vo.setOrderSn(order.getOrderSn());
        vo.setStatus(order.getStatus());
        vo.setPaid(order.getStatus() != null && order.getStatus() != 0 && order.getStatus() != 4);
        vo.setPayType(order.getPayType());
        vo.setPayAmount(order.getPayAmount());
        vo.setPayTime(order.getPayTime());
        vo.setTradeStatus(tradeStatus);
        return Result.success(vo);
    }

    /**
     * 使用订单首个商品名称作为支付描述
     */
    private String buildDescription(Order order) {
        try {
            OrderItem item = orderItemService.lambdaQuery()
                    .eq(OrderItem::getOrderId, order.getId())
                    .last("limit 1")
                    .one();
            if (item != null && StrUtil.isNotBlank(item.getProductName())) {
                String name = item.getProductName();
                return name.length() > 40 ? name.substring(0, 40) : name;
            }
        } catch (Exception e) {
            log.warn("获取订单商品描述失败: orderSn={}, error={}", order.getOrderSn(), e.getMessage());
        }
        return "Chabst Mall订单 " + order.getOrderSn();
    }
}
