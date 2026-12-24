package com.dongd.oms.controller;


import com.dongd.common.pojo.dto.oms.CartDto;
import com.dongd.common.pojo.dto.oms.DeliveryDto;
import com.dongd.common.pojo.dto.oms.OrderDto;
import com.dongd.common.pojo.dto.oms.OrderDetailDto;
import com.dongd.common.pojo.dto.oms.UserOwnedSkuDto;
import com.dongd.common.util.PageResult;
import com.dongd.common.util.Result;
import com.dongd.common.valid.Insert;
import com.dongd.oms.pojo.entity.Order;
import com.dongd.oms.pojo.vo.ConfirmOrderVo;
import com.dongd.oms.pojo.vo.OrderDetail;
import com.dongd.oms.service.IOrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 订单控制器
 * <p>
 * 提供订单的创建、查询、取消、支付、发货等功能的接口
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
@Tag(name = "订单管理")
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/order")
public class OrderController {

    /**
     * 订单服务接口
     */
    private final IOrderService orderService;

    /**
     * 获取确认订单信息
     * <p>
     * 根据购物车数据或商品ID列表，返回订单确认页面所需的信息
     * </p>
     *
     * @param cartDto 购物车数据（可选）
     * @param cartIds     商品ID列表
     * @return 确认订单信息
     */
    @PreAuthorize("hasRole('USER')")
    @PostMapping("/get-confirm-order")
    @Operation(summary = "获取确认订单信息")
    public Result<ConfirmOrderVo> getConfirmOrder(
            @RequestBody(required = false) CartDto cartDto,
            @RequestParam(required = false) List<Long> cartIds,
            @RequestParam(required = false) Long flashPromotionId,
            @RequestParam(required = false) Long flashPromotionSessionId,
            @RequestParam(required = false) Long addressId) {
        return orderService.getConfirmOrder(cartDto, cartIds, flashPromotionId, flashPromotionSessionId, addressId);
    }

    /**
     * 生成订单
     * <p>
     * 用户提交订单，创建新订单并扣减库存
     * </p>
     *
     * @param orderDto 订单数据
     * @return 包含订单ID的响应
     */
    @PreAuthorize("hasRole('USER')")
    @PostMapping("/genereate-order")
    @Operation(summary = "生成订单")
    public Result<Map<String, Object>> generateOrder(@RequestBody @Validated(Insert.class) @NotNull(message = "订单信息不能为空") OrderDto orderDto) {
        return orderService.generateOrder(orderDto);
    }

    /**
     * 更新订单信息（管理员）
     * <p>
     * 管理员更新订单的详细信息
     * </p>
     *
     * @param orderDetailDto 订单详细信息
     * @return 操作结果
     */
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/update")
    @Operation(summary = "更新订单信息")
    public Result<Void> updateOrder(@RequestBody @Validated @NotNull(message = "订单信息不能为空") OrderDetailDto orderDetailDto) {
        return orderService.updateOrder(orderDetailDto);
    }

    /**
     * 取消订单（用户操作）
     * <p>
     * 用户主动取消订单，恢复库存和优惠券
     * </p>
     *
     * @param id 订单ID
     * @return 操作结果
     */
    @PreAuthorize("hasRole('USER')")
    @PutMapping("/cancel-order/{id}")
    @Operation(summary = "取消订单")
    public Result<Void> cancelOrder(@PathVariable Long id) {
        return orderService.cancelOrder(id);
    }

    /**
     * 根据状态分页查询当前用户订单
     * <p>
     * 用户查询自己的订单列表，可按状态筛选
     * </p>
     *
     * @param current 当前页码
     * @param status  订单状态（可选）
     * @return 订单列表
     */
    @PreAuthorize("hasRole('USER')")
    @GetMapping("/page-by-status")
    @Operation(summary = "查询用户订单列表")
    public Result<List<OrderDetail>> page(Long current,
                                         @Parameter(name = "null-全部 0-待付款 1-待发货 2-已发货 3-已完成 4-已关闭") @RequestParam(required = false) Byte status) {
        return orderService.getUserOrderPage(current, status);
    }

    /**
     * 统计当前用户各状态订单数量（待付款/待发货/已发货）
     *
     * @return 各状态订单数量
     */
    @PreAuthorize("hasRole('USER')")
    @GetMapping("/status-count")
    @Operation(summary = "统计用户各状态订单数量")
    public Result<com.dongd.oms.pojo.vo.OrderStatusCountVo> statusCount() {
        return orderService.getUserOrderStatusCount();
    }

    /**
     * 根据ID查询订单详情
     * <p>
     * 查询订单的详细信息，包括订单项、地址、支付信息等
     * </p>
     *
     * @param id 订单ID
     * @return 订单详情
     */
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    @GetMapping("/get-by-id/{id}")
    @Operation(summary = "查询订单详情")
    public Result<OrderDetail> getById(@PathVariable Long id) {
        return orderService.getOrderDetailById(id);
    }

    /**
     * 查询订单物流信息
     */
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    @GetMapping("/logistics/{id}")
    @Operation(summary = "查询订单物流信息")
    public Result<com.dongd.common.pojo.dto.oms.LogisticsDto> getLogistics(@PathVariable Long id) {
        return orderService.getOrderLogistics(id);
    }

    /**
     * 确认收货
     * <p>
     * 用户确认收货，订单状态更新为已完成
     * </p>
     *
     * @param id 订单ID
     * @return 操作结果
     */
    @PreAuthorize("hasRole('USER')")
    @PutMapping("/confirm-received")
    @Operation(summary = "确认收货")
    public Result<Void> confirmReceived(Long id) {
        return orderService.confirmReceived(id);
    }

    /**
     * 删除订单（用户操作）
     * <p>
     * 用户删除已取消或已完成的订单
     * </p>
     *
     * @param id 订单ID
     * @return 操作结果
     */
    @PreAuthorize("hasRole('USER')")
    @DeleteMapping("/remove-by-id/{id}")
    @Operation(summary = "删除订单")
    public Result<Void> removeById(@PathVariable Long id) {
        return orderService.deleteById(id);
    }

    /**
     * 分页查询订单（管理员）
     * <p>
     * 管理员查询所有订单列表
     * </p>
     *
     * @param current 当前页码
     * @return 订单列表
     */
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/page")
    @Operation(summary = "查询所有订单")
    public Result<List<Order>> page(Long current) {
        return Result.success(orderService.pageOrder(current));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/admin-page")
    @Operation(summary = "后台分页查询订单（支持状态与订单号筛选）")
    public Result<PageResult<Order>> adminPage(
            @RequestParam(defaultValue = "1") Long current,
            @RequestParam(defaultValue = "10") Long size,
            @RequestParam(required = false) Byte status,
            @RequestParam(required = false) String orderSn) {
        return Result.success(orderService.adminPage(current, size, status, orderSn));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/count-stats")
    @Operation(summary = "统计各状态订单数量")
    public Result<Map<String, Long>> countStats() {
        return Result.success(orderService.countStats());
    }

    /**
     * 批量发货
     * <p>
     * 管理员批量设置订单的物流信息
     * </p>
     *
     * @param deliveryDTOList 发货信息列表
     * @return 操作结果
     */
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/delivery-batch")
    @Operation(summary = "批量发货")
    public Result<Void> deliveryBatch(@RequestBody List<DeliveryDto> deliveryDTOList) {
        return orderService.deliveryBatch(deliveryDTOList);
    }

    /**
     * 批量关闭订单
     * <p>
     * 管理员批量取消订单
     * </p>
     *
     * @param ids 订单ID列表
     * @return 操作结果
     */
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/close-batch")
    @Operation(summary = "批量关闭订单")
    public Result<Void> closeBatch(@RequestBody @NotEmpty List<Long> ids) {
        return orderService.closeBatch(ids);
    }

    /**
     * 批量删除订单
     * <p>
     * 管理员批量删除订单
     * </p>
     *
     * @param ids 订单ID列表
     * @return 操作结果
     */
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/remove-by-id-batch")
    @Operation(summary = "批量删除订单")
    public Result<Void> removeByIdBatch(@RequestBody List<Long> ids) {
        orderService.removeBatchByIds(ids);
        return Result.success();
    }

    /**
     * 获取购买过指定商品的会员ID列表
     * <p>
     * 根据商品ID查询所有购买过该商品的用户ID
     * </p>
     *
     * @param id 商品ID
     * @return 会员ID列表
     */
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/get-member-ids-by-product-id/{id}")
    @Operation(summary = "查询购买商品的会员")
    public Result<List<Long>> getMemberIds(@PathVariable Long id) {
        return Result.success(orderService.listWhoBought(id));
    }

    /**
     * 获取用户已拥有的SKU列表
     * <p>
     * 查询当前用户购买过且订单状态为已完成的商品SKU
     * 同一SKU只返回一条记录，按最新购买时间降序排列
     * </p>
     *
     * @return 用户拥有的SKU列表
     */
    @PreAuthorize("hasRole('USER')")
    @GetMapping("/my-owned-skus")
    @Operation(summary = "获取用户已拥有的SKU列表")
    public Result<List<UserOwnedSkuDto>> getUserOwnedSkus() {
        return Result.success(orderService.getUserOwnedSkus());
    }
}