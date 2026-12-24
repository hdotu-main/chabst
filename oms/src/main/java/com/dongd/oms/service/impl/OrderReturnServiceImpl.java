package com.dongd.oms.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.dongd.common.pojo.dto.oms.OrderReturnDto;
import com.dongd.common.util.MinioUtil;
import com.dongd.common.util.Result;
import com.dongd.common.util.UserHolder;
import com.dongd.oms.mapper.OrderReturnMapper;
import com.dongd.oms.pojo.entity.Order;
import com.dongd.oms.pojo.entity.OrderItem;
import com.dongd.oms.pojo.entity.OrderReturn;
import com.dongd.oms.pojo.entity.ProofPicture;
import com.dongd.oms.service.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * <p>
 * 订单退货 服务实现类
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OrderReturnServiceImpl extends ServiceImpl<OrderReturnMapper, OrderReturn> implements IOrderReturnService {

    private final IProofPictureService proofPictureService;
    private final MinioUtil minioUtil;
    private final IOrderService orderService;
    private final IOrderItemService orderItemService;
    private final AlipayService alipayService;
    private final WeChatPayService weChatPayService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> returnItem(OrderReturnDto orderReturnDto) {
        Long userId = UserHolder.getUserId();
        if (orderReturnDto.getOrderId() == null) {
            return Result.error("订单id不能为空");
        }
        Order order = orderService.getById(orderReturnDto.getOrderId());
        if (order == null) {
            return Result.error("订单不存在");
        }
        if (!order.getMemberId().equals(userId)) {
            return Result.error("无权操作该订单");
        }
        if (order.getStatus() != 1 && order.getStatus() != 2 && order.getStatus() != 3) {
            return Result.error("当前状态无法退货");
        }
        if (orderReturnDto.getReturnAmount() == null || orderReturnDto.getReturnAmount().compareTo(BigDecimal.ZERO) <= 0) {
            return Result.error("退货金额必须大于0");
        }
        if (order.getPayAmount() == null || orderReturnDto.getReturnAmount().compareTo(order.getPayAmount()) > 0) {
            return Result.error("退货金额不能超过实付金额");
        }
        if (orderReturnDto.getProductId() != null) {
            boolean ownsProduct = orderItemService.lambdaQuery()
                    .eq(OrderItem::getOrderId, order.getId())
                    .eq(OrderItem::getProductId, orderReturnDto.getProductId())
                    .exists();
            if (!ownsProduct) {
                return Result.error("退货商品不属于该订单");
            }
        }
        boolean alreadyApplying = lambdaQuery()
                .eq(OrderReturn::getOrderId, order.getId())
                .in(OrderReturn::getStatus, 0, 1)
                .exists();
        if (alreadyApplying) {
            return Result.error("该订单已有正在处理的退货申请");
        }

        OrderReturn orderReturn = BeanUtil.copyProperties(orderReturnDto, OrderReturn.class);
        orderReturn.setId(null);
        orderReturn.setOrderSn(order.getOrderSn());
        orderReturn.setMemberId(userId);
        orderReturn.setMemberName(StrUtil.isNotBlank(order.getMemberName()) ? order.getMemberName() : orderReturnDto.getMemberName());
        orderReturn.setStatus((byte) 0);
        save(orderReturn);
        if (CollUtil.isNotEmpty(orderReturnDto.getProofPictures())) {
            proofPictureService.saveBatch(
                    orderReturnDto.getProofPictures().stream()
                            .map(url -> {
                                ProofPicture proofPicture = new ProofPicture();
                                proofPicture.setOrderReturnId(orderReturn.getId());
                                proofPicture.setUrl(url);
                                return proofPicture;
                            })
                            .toList()
            );
        }
        return Result.success();
    }

    @Override
    public Result<String> upload(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return Result.error("文件不能为空");
        }
        return Result.success(minioUtil.upload(file));
    }

    @Override
    public Result<Void> removeFile(String url) {
        if (url == null || url.isBlank()) {
            return Result.error("文件地址不能为空");
        }
        minioUtil.remove(url);
        return Result.success();
    }

    @Override
    public List<OrderReturn> pageReturn(Long current, Integer status) {
        long pageNo = current == null || current < 1 ? 1 : current;
        return lambdaQuery()
                .eq(status != null, OrderReturn::getStatus, status)
                .orderByDesc(OrderReturn::getCreateTime)
                .page(new Page<>(pageNo, 10))
                .getRecords();
    }

    @Override
    public List<OrderReturn> pageMyReturn(Long current, Integer status) {
        long pageNo = current == null || current < 1 ? 1 : current;
        Long userId = UserHolder.getUserId();
        List<OrderReturn> records = lambdaQuery()
                .eq(OrderReturn::getMemberId, userId)
                .eq(status != null, OrderReturn::getStatus, status)
                .orderByDesc(OrderReturn::getCreateTime)
                .page(new Page<>(pageNo, 10))
                .getRecords();
        // 兼容历史数据中 order_id 与订单号/归属人不一致的情况：按订单号+当前用户校正订单ID，
        // 避免从退货列表进入订单详情时提示“无权访问此订单”；无法关联到当前用户订单的记录不返回
        return records.stream()
                .peek(record -> record.setOrderId(resolveAccessibleOrderId(record, userId)))
                .filter(record -> record.getOrderId() != null)
                .toList();
    }

    /**
     * 解析当前用户可访问的订单ID：优先使用原订单ID，校验不通过时按订单号+会员兜底匹配
     */
    private Long resolveAccessibleOrderId(OrderReturn record, Long userId) {
        if (userId == null) {
            return null;
        }
        Long orderId = record.getOrderId();
        if (orderId != null) {
            Order order = orderService.getById(orderId);
            if (order != null && userId.equals(order.getMemberId())) {
                return orderId;
            }
        }
        String orderSn = record.getOrderSn();
        if (StrUtil.isBlank(orderSn)) {
            return null;
        }
        Order orderBySn = orderService.lambdaQuery()
                .eq(Order::getOrderSn, orderSn)
                .eq(Order::getMemberId, userId)
                .last("limit 1")
                .one();
        return orderBySn != null ? orderBySn.getId() : null;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> approveReturn(Long orderReturnId) {
        OrderReturn orderReturn = getById(orderReturnId);
        if (orderReturn == null) {
            return Result.error("退货记录不存在");
        }
        if (orderReturn.getStatus() != 0) {
            return Result.error("退货记录状态不正确，当前状态: " + getStatusDesc(orderReturn.getStatus()));
        }

        Order order = orderService.getById(orderReturn.getOrderId());
        if (order == null) {
            return Result.error("订单不存在");
        }
        if (order.getPayType() == null || (order.getPayType() != 1 && order.getPayType() != 2)) {
            return Result.error("订单支付方式不支持退款");
        }
        if (orderReturn.getReturnAmount() == null || orderReturn.getReturnAmount().compareTo(BigDecimal.ZERO) <= 0
                || order.getPayAmount() == null || orderReturn.getReturnAmount().compareTo(order.getPayAmount()) > 0) {
            return Result.error("退货金额不合法");
        }

        // 使用条件更新锁定状态，防止并发重复退款
        boolean locked = lambdaUpdate()
                .eq(OrderReturn::getId, orderReturnId)
                .eq(OrderReturn::getStatus, (byte) 0)
                .set(OrderReturn::getStatus, (byte) 1)
                .set(OrderReturn::getHandlerId, UserHolder.getUserId())
                .set(OrderReturn::getHandleTime, LocalDateTime.now())
                .update();
        if (!locked) {
            return Result.error("退货记录已被处理");
        }

        try {
            String refundId;
            if (order.getPayType() == 1) {
                refundId = alipayService.refund(
                        order.getOrderSn(),
                        order.getTradeNo(),
                        orderReturn.getReturnAmount(),
                        orderReturn.getReason() != null ? orderReturn.getReason() : "商品退货"
                );
            } else {
                refundId = weChatPayService.refund(
                        order.getOrderSn(),
                        order.getTradeNo(),
                        orderReturn.getReturnAmount(),
                        orderReturn.getReason() != null ? orderReturn.getReason() : "商品退货"
                );
            }
            if (refundId == null) {
                throw new RuntimeException("退款接口未返回退款单号");
            }

            lambdaUpdate()
                    .eq(OrderReturn::getId, orderReturnId)
                    .set(OrderReturn::getStatus, (byte) 2)
                    .set(OrderReturn::getHandleTime, LocalDateTime.now())
                    .update();

            log.info("退货审核通过并退款成功: orderReturnId={}, refundId={}", orderReturnId, refundId);
            return Result.success();
        } catch (Exception e) {
            log.error("退货退款失败: orderReturnId={}, error={}", orderReturnId, e.getMessage(), e);
            lambdaUpdate()
                    .eq(OrderReturn::getId, orderReturnId)
                    .set(OrderReturn::getStatus, (byte) 3)
                    .set(OrderReturn::getHandleNote, "退款失败: " + e.getMessage())
                    .set(OrderReturn::getHandleTime, LocalDateTime.now())
                    .update();
            return Result.error("退款失败: " + e.getMessage());
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> rejectReturn(Long orderReturnId, String rejectReason) {
        OrderReturn orderReturn = getById(orderReturnId);
        if (orderReturn == null) {
            return Result.error("退货记录不存在");
        }
        if (orderReturn.getStatus() != 0) {
            return Result.error("退货记录状态不正确，当前状态: " + getStatusDesc(orderReturn.getStatus()));
        }
        boolean updated = lambdaUpdate()
                .eq(OrderReturn::getId, orderReturnId)
                .eq(OrderReturn::getStatus, (byte) 0)
                .set(OrderReturn::getStatus, (byte) 3)
                .set(OrderReturn::getHandlerId, UserHolder.getUserId())
                .set(OrderReturn::getHandleNote, rejectReason)
                .set(OrderReturn::getHandleTime, LocalDateTime.now())
                .update();
        if (!updated) {
            return Result.error("退货记录已被处理");
        }
        log.info("退货申请已拒绝: orderReturnId={}, reason={}", orderReturnId, rejectReason);
        return Result.success();
    }

    private String getStatusDesc(Byte status) {
        return switch (status) {
            case 0 -> "待处理";
            case 1 -> "退货中";
            case 2 -> "已完成";
            case 3 -> "已拒绝";
            default -> "未知状态";
        };
    }
}
