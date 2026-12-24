package com.dongd.oms.mapper;

import com.dongd.common.pojo.dto.oms.UserOwnedSkuDto;
import com.dongd.oms.pojo.entity.OrderItem;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * <p>
 * 订单内所含商品 Mapper 接口
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
public interface OrderItemMapper extends BaseMapper<OrderItem> {

    /**
     * 查询用户已拥有的SKU列表（去重）
     * <p>
     * 查询用户购买过且订单状态为已完成(status=3)的商品SKU
     * 按最新购买时间降序排列，同一SKU只返回一条记录
     * </p>
     *
     * @param userId 用户ID
     * @return 用户拥有的SKU列表
     */
    @Select("SELECT DISTINCT oi.sku_id, oi.sku_code, oi.product_id, oi.product_name, " +
            "oi.specs, oi.cover, MAX(oi.amount) as amount, SUM(oi.quantity) as quantity, " +
            "MAX(o.create_time) as purchase_time " +
            "FROM order_item oi " +
            "LEFT JOIN \"order\" o ON oi.order_id = o.id " +
            "WHERE o.member_id = #{userId} AND o.status = 3 " +
            "GROUP BY oi.sku_id, oi.sku_code, oi.product_id, oi.product_name, oi.specs, oi.cover " +
            "ORDER BY purchase_time DESC")
    List<UserOwnedSkuDto> getUserOwnedSkuList(@Param("userId") Long userId);

}
