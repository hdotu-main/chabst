package com.dongd.oms.service.impl;

import com.dongd.oms.pojo.entity.OrderItem;
import com.dongd.oms.mapper.OrderItemMapper;
import com.dongd.oms.service.IOrderItemService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 订单内所含商品 服务实现类
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
@Service
public class OrderItemServiceImpl extends ServiceImpl<OrderItemMapper, OrderItem> implements IOrderItemService {

}
