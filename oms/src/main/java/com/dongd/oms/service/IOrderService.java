package com.dongd.oms.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.dongd.common.pojo.dto.oms.CartDto;
import com.dongd.common.pojo.dto.oms.DeliveryDto;
import com.dongd.common.pojo.dto.oms.OrderDto;
import com.dongd.common.pojo.dto.oms.OrderDetailDto;
import com.dongd.common.pojo.dto.oms.UserOwnedSkuDto;
import com.dongd.common.util.PageResult;
import com.dongd.common.util.Result;
import com.dongd.oms.pojo.entity.Order;
import com.dongd.oms.pojo.vo.ConfirmOrderVo;
import com.dongd.oms.pojo.vo.OrderDetail;

import java.util.List;
import java.util.Map;

/**
 * 订单服务接口
 * <p>
 * 提供订单创建、查询、取消、支付、发货等核心功能
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
public interface IOrderService extends IService<Order> {

    /**
     * 获取确认订单信息
     * <p>
     * 根据购物车数据或商品ID列表，返回订单确认页面所需的信息
     * 包括商品信息、地址、优惠券、积分等
     * </p>
     *
     * @param cartDto 购物车数据
     * @param ids     商品ID列表
     * @return 确认订单信息
     */
    Result<ConfirmOrderVo> getConfirmOrder(CartDto cartDto, List<Long> ids, Long flashPromotionId, Long flashPromotionSessionId, Long addressId);

    /**
     * 生成订单
     * <p>
     * 创建订单的主要流程：
     * 1. 使用分布式锁防止并发创建订单
     * 2. 计算订单金额（商品金额、运费、优惠抵扣等）
     * 3. 扣减库存
     * 4. 使用积分和优惠券
     * 5. 保存订单和订单项
     * 6. 清空购物车
     * </p>
     *
     * @param orderDto 订单数据
     * @return 包含订单ID的响应
     */
    Result<Map<String, Object>> generateOrder(OrderDto orderDto);

    /**
     * 取消订单（用户操作）
     * <p>
     * 用户主动取消订单，恢复库存和优惠券
     * </p>
     *
     * @param id 订单ID
     * @return 操作结果
     */
    Result<Void> cancelOrder(Long id);

    /**
     * 系统取消订单
     * <p>
     * 定时任务调用，取消超时未支付的订单
     * </p>
     *
     * @param id 订单ID
     */
    void cancelOrderSystem(Long id);

    /**
     * 分页查询用户订单（按状态筛选）
     * <p>
     * 根据订单状态分页查询当前用户的订单列表
     * </p>
     *
     * @param current 当前页码
     * @param status  订单状态（可选）
     * @return 订单列表
     */
    Result<List<OrderDetail>> getUserOrderPage(Long current, Byte status);

    /**
     * 统计当前用户各状态订单数量（待付款/待发货/已发货）
     *
     * @return 各状态订单数量
     */
    Result<com.dongd.oms.pojo.vo.OrderStatusCountVo> getUserOrderStatusCount();

    /**
     * 根据ID查询订单详情
     * <p>
     * 查询订单的详细信息，包括订单项、地址、支付信息等
     * </p>
     *
     * @param id 订单ID
     * @return 订单详情
     */
    Result<OrderDetail> getOrderDetailById(Long id);

    /**
     * 查询订单物流信息
     *
     * @param id 订单ID
     * @return 物流信息
     */
    Result<com.dongd.common.pojo.dto.oms.LogisticsDto> getOrderLogistics(Long id);

    /**
     * 确认收货
     * <p>
     * 用户确认收货，订单状态更新为已完成
     * </p>
     *
     * @param id 订单ID
     * @return 操作结果
     */
    Result<Void> confirmReceived(Long id);

    /**
     * 删除订单（用户操作）
     * <p>
     * 用户删除已取消或已完成的订单（软删除）
     * </p>
     *
     * @param id 订单ID
     * @return 操作结果
     */
    Result<Void> deleteById(Long id);

    /**
     * 支付成功处理（通过订单号）
     * <p>
     * 支付渠道回调或主动查询确认支付成功后调用，根据订单号和状态处理支付成功
     * </p>
     *
     * @param orderSn 订单号
     * @param payType 支付方式【1->支付宝 2->微信】
     * @param tradeNo 支付渠道交易号
     */
    void paySuccessByOrderSn(String orderSn, Byte payType, String tradeNo);

    /**
     * 分页查询订单（管理员）
     * <p>
     * 管理员查询所有订单列表
     * </p>
     *
     * @param current 当前页码
     * @return 订单列表
     */
    List<Order> pageOrder(Long current);

    /**
     * 后台分页查询订单（支持状态与订单号筛选）
     */
    PageResult<Order> adminPage(Long current, Long size, Byte status, String orderSn);

    /**
     * 统计各状态订单数量
     */
    Map<String, Long> countStats();

    /**
     * 批量发货
     * <p>
     * 管理员批量设置订单的物流信息
     * </p>
     *
     * @param deliveryDTOList 发货信息列表
     * @return 操作结果
     */
    Result<Void> deliveryBatch(List<DeliveryDto> deliveryDTOList);

    /**
     * 批量关闭订单
     * <p>
     * 管理员批量取消订单
     * </p>
     *
     * @param ids 订单ID列表
     * @return 操作结果
     */
    Result<Void> closeBatch(List<Long> ids);

    /**
     * 更新订单信息（管理员）
     * <p>
     * 管理员更新订单的详细信息
     * </p>
     *
     * @param orderDetailDto 订单详细信息
     * @return 操作结果
     */
    Result<Void> updateOrder(OrderDetailDto orderDetailDto);

    /**
     * 查询购买过指定商品的会员ID列表
     * <p>
     * 根据商品ID查询所有购买过该商品的用户ID
     * </p>
     *
     * @param id 商品ID
     * @return 会员ID列表
     */
    List<Long> listWhoBought(Long id);

    /**
     * 获取用户已拥有的SKU列表
     * <p>
     * 查询当前用户购买过且订单状态为已完成的商品SKU
     * 同一SKU只返回一条记录，按最新购买时间降序排列
     * </p>
     *
     * @return 用户拥有的SKU列表
     */
    List<UserOwnedSkuDto> getUserOwnedSkus();
}
