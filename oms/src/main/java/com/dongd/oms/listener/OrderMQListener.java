package com.dongd.oms.listener;

import com.dongd.oms.service.IOrderService;
import io.seata.spring.annotation.GlobalTransactional;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class OrderMQListener {

    private final IOrderService orderService;

    @GlobalTransactional
    @RabbitListener(queues = "cancel-order.queue")
    public void cancelOrder(Long id) {
        orderService.cancelOrderSystem(id);
    }
}
