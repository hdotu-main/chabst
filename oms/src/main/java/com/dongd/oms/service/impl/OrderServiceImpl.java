package com.dongd.oms.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.dongd.common.pojo.dto.crm.MemberAddressDto;
import com.dongd.common.pojo.dto.crm.MemberBasicDto;
import com.dongd.common.pojo.dto.oms.*;
import com.dongd.common.pojo.dto.pms.ProductDto;
import com.dongd.common.pojo.dto.pms.SkuProductDto;
import com.dongd.common.pojo.dto.pms.SkuStockDto;
import com.dongd.common.pojo.dto.sms.CouponDto;
import com.dongd.common.pojo.dto.sms.FullReductionDto;
import com.dongd.common.pojo.dto.sms.LadderDto;
import com.dongd.common.util.PageResult;
import com.dongd.common.util.Result;
import com.dongd.common.util.UserHolder;
import com.dongd.oms.feign.CrmFeignService;
import com.dongd.oms.feign.PmsFeignService;
import com.dongd.oms.feign.SmsFeignService;
import com.dongd.oms.mapper.OrderDeliveryMapper;
import com.dongd.oms.mapper.OrderItemMapper;
import com.dongd.oms.mapper.OrderMapper;
import com.dongd.oms.mapper.OrderReturnMapper;
import com.dongd.oms.pojo.dto.FreightCalcItem;
import com.dongd.oms.pojo.entity.Cart;
import com.dongd.oms.pojo.entity.Order;
import com.dongd.oms.pojo.entity.OrderDelivery;
import com.dongd.oms.pojo.entity.OrderItem;
import com.dongd.oms.pojo.entity.OrderReturn;
import com.dongd.oms.pojo.vo.ConfirmOrderVo;
import com.dongd.oms.pojo.vo.OrderDetail;
import com.dongd.oms.service.FreightException;
import com.dongd.oms.service.ICartService;
import com.dongd.oms.service.IFreightService;
import com.dongd.oms.service.IOrderItemService;
import com.dongd.oms.service.IOrderService;
import io.seata.spring.annotation.GlobalTransactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.seata.core.context.RootContext;
import org.redisson.api.RBucket;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.Executor;
import java.util.function.Supplier;

/**
 * 订单服务实现类
 * <p>
 * 提供订单创建、查询、取消、支付、发货等核心功能实现
 * 使用分布式锁保证并发安全，使用Seata实现分布式事务
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OrderServiceImpl extends ServiceImpl<OrderMapper, Order> implements IOrderService {

    /**
     * 营销服务Feign客户端（优惠券、满减等）
     */
    private final SmsFeignService smsFeignService;

    /**
     * 购物车服务
     */
    private final ICartService cartService;

    /**
     * 客户关系服务Feign客户端（会员积分）
     */
    private final CrmFeignService crmFeignService;

    /**
     * 订单项服务
     */
    private final IOrderItemService orderItemService;

    /**
     * 订单项Mapper
     */
    private final OrderItemMapper orderItemMapper;

    /**
     * 商品服务Feign客户端
     */
    private final PmsFeignService pmsFeignService;

    /**
     * RabbitMQ模板，用于发送延迟消息（订单超时取消）
     */
    private final RabbitTemplate rabbitTemplate;

    /**
     * Redisson客户端，用于实现分布式锁
     */
    private final RedissonClient redissonClient;

    private final IFreightService freightService;

    private final OrderDeliveryMapper orderDeliveryMapper;

    /**
     * 订单退货Mapper
     */
    private final OrderReturnMapper orderReturnMapper;

    /**
     * IO密集型线程池，用于并行执行互不依赖的远程调用
     */
    private final Executor ioExecutor;

    /**
     * 获取确认订单信息
     * <p>
     * 流程：
     * 1. 获取购物车商品或直接购买的商品
     * 2. 计算总金额和运费
     * 3. 获取用户地址列表
     * 4. 获取可用优惠券列表
     * </p>
     *
     * @param cartDto 购物车数据（直接购买时使用）
     * @param ids     购物车项ID列表
     * @return 确认订单信息
     */
    @Override
    public Result<ConfirmOrderVo> getConfirmOrder(CartDto cartDto, List<Long> ids, Long flashPromotionId, Long flashPromotionSessionId, Long addressId) {
        ConfirmOrderVo confirmOrderVo = new ConfirmOrderVo();
        Long userId = UserHolder.getUserId();

        // 地址、优惠券、会员信息互不依赖，提前并行查询，避免串行等待远程接口
        CompletableFuture<List<MemberAddressDto>> addressFuture =
                supplyAsyncWithUser(() -> crmFeignService.listByUserId(userId).getData());
        CompletableFuture<List<CouponDto>> couponFuture =
                supplyAsyncWithUser(() -> smsFeignService.listWholeByUserId(userId).getData());
        CompletableFuture<MemberBasicDto> memberFuture =
                supplyAsyncWithUser(() -> crmFeignService.getBasicById(userId).getData());

        List<Cart> cartList = new ArrayList<>();
        List<FreightCalcItem> freightItems = new ArrayList<>();
        if (cartDto == null) {
            if (CollUtil.isEmpty(ids)) {
                return Result.error("请选择要结算的商品");
            }
            cartList = cartService.lambdaQuery()
                    .in(Cart::getId, ids)
                    .eq(Cart::getMemberId, userId)
                    .list();
            if (CollUtil.isEmpty(cartList)) {
                return Result.error("结算商品不存在");
            }
            try {
                freightItems = buildFreightItems(cartList);
            } catch (FreightException e) {
                return Result.error(e.getMessage());
            }
        } else {
            if (cartDto.getProductId() == null || cartDto.getSkuId() == null
                    || cartDto.getQuantity() == null || cartDto.getQuantity() <= 0) {
                return Result.error("商品参数错误");
            }
            CompletableFuture<SkuProductDto> skuProductFuture =
                    supplyAsyncWithUser(() -> pmsFeignService.getProductBySkuId(cartDto.getSkuId()).getData());
            SkuProductDto skuProduct = await(skuProductFuture);
            if (skuProduct == null || !cartDto.getProductId().equals(skuProduct.getProductId())) {
                return Result.error("商品规格不存在");
            }
            if (skuProduct.getProductName() == null) {
                return Result.error("商品不存在");
            }
            ProductDto productDto = toProductDto(skuProduct);
            SkuStockDto skuStockDto = toSkuStockDto(skuProduct);
            boolean flashActive = false;
            if (productDto.getPromotionType() != null && productDto.getPromotionType() == 4
                    && flashPromotionId != null && flashPromotionSessionId != null) {
                Boolean flashStatus = smsFeignService.judgeFlashStatus(productDto.getId(), flashPromotionId, flashPromotionSessionId).getData();
                flashActive = Boolean.TRUE.equals(flashStatus);
            }
            BigDecimal amount = calculatePromotionAmount(productDto, skuStockDto, cartDto.getQuantity(), flashActive);

            Cart cart = BeanUtil.copyProperties(cartDto, Cart.class);
            cart.setAmount(amount);
            cart.setCover(skuStockDto.getPicture());
            cart.setProductName(productDto.getName());
            cart.setProductSn(productDto.getProductSn());
            cart.setFreightAmount(BigDecimal.ZERO);
            cartList.add(cart);
            freightItems.add(new FreightCalcItem(productDto.getId(), productDto.getFreightId(),
                    productDto.getWeight(), cartDto.getQuantity()));
        }

        if (CollUtil.isEmpty(cartList)) {
            return Result.error("结算商品不存在");
        }

        BigDecimal totalAmount = BigDecimal.ZERO;
        for (Cart cart : cartList) {
            if (cart.getAmount() == null) {
                return Result.error("商品金额计算失败");
            }
            totalAmount = totalAmount.add(cart.getAmount());
        }

        List<MemberAddressDto> memberAddressDTOList = await(addressFuture);
        confirmOrderVo.setMemberAddressDTOList(memberAddressDTOList);

        // 选择收货地址：优先使用传入地址，其次默认地址，最后第一个地址
        MemberAddressDto selectedAddress = null;
        if (memberAddressDTOList != null && !memberAddressDTOList.isEmpty()) {
            if (addressId != null) {
                selectedAddress = memberAddressDTOList.stream()
                        .filter(address -> addressId.equals(address.getId()))
                        .findFirst()
                        .orElse(null);
                if (selectedAddress == null) {
                    return Result.error("收货地址不存在或无权使用");
                }
            } else {
                selectedAddress = memberAddressDTOList.stream()
                        .filter(address -> Integer.valueOf(1).equals(address.getDefaultStatus()))
                        .findFirst()
                        .orElse(memberAddressDTOList.get(0));
            }
            confirmOrderVo.setAddress(selectedAddress);
        }

        // 运费始终按当前商品与模板重新计算，不信任购物车中的旧快照
        FreightCalcResult freightResult;
        try {
            freightResult = freightService.calculate(freightItems,
                    selectedAddress == null ? null : selectedAddress.getProvince(),
                    selectedAddress == null ? null : selectedAddress.getCity(),
                    totalAmount);
        } catch (FreightException e) {
            return Result.error(e.getMessage());
        }
        BigDecimal totalFreightFee = freightResult.getTotalAmount() == null
                ? BigDecimal.ZERO : freightResult.getTotalAmount();
        if (cartDto != null && !cartList.isEmpty()) {
            cartList.getFirst().setFreightAmount(totalFreightFee);
        }
        confirmOrderVo.setTotalAmount(totalAmount);
        confirmOrderVo.setFreightAmount(totalFreightFee);
        confirmOrderVo.setFreightDetail(freightResult);
        confirmOrderVo.setCartItems(cartList);

        List<CouponDto> couponDTOList = await(couponFuture);
        if (CollUtil.isNotEmpty(couponDTOList)) {
            // 只返回满足当前订单金额门槛的优惠券
            BigDecimal goodsTotal = totalAmount;
            couponDTOList = couponDTOList.stream()
                    .filter(coupon -> coupon.getUseThreshold() == null
                            || goodsTotal.compareTo(coupon.getUseThreshold()) >= 0)
                    .toList();
        }
        confirmOrderVo.setCouponDTOList(couponDTOList);

        confirmOrderVo.setPayAmount(totalAmount.add(totalFreightFee));

        MemberBasicDto memberBasic = await(memberFuture);
        if (memberBasic != null) {
            confirmOrderVo.setPointes(memberBasic.getPoints() == null
                    ? BigDecimal.ZERO : BigDecimal.valueOf(memberBasic.getPoints()));
        }

        return Result.success(confirmOrderVo);
    }

    @Override
    @GlobalTransactional
    @Transactional(rollbackFor = Exception.class)
    public Result<Map<String, Object>> generateOrder(OrderDto orderDto) {
        Long userId = UserHolder.getUserId();
        if (userId == null) {
            return Result.error("请先登录");
        }
        String lockKey = "order:lock:" + userId;
        RLock lock = redissonClient.getLock(lockKey);
        boolean locked = false;
        RBucket<String> idemBucket = null;
        boolean idemAcquired = false;
        boolean orderCreated = false;
        List<CompletableFuture<Void>> pendingWrites = new ArrayList<>();
        try {
            if (!lock.tryLock(10, 30, java.util.concurrent.TimeUnit.SECONDS)) {
                log.warn("订单处理中，用户: {}", userId);
                return Result.error("订单处理中，请稍后重试");
            }
            locked = true;

            // 请求级幂等控制：同一请求标识在成功下单后 10 分钟内重复提交直接返回已有订单
            String idempotencyKey = StrUtil.trimToNull(orderDto.getIdempotencyKey());
            if (idempotencyKey != null) {
                if (idempotencyKey.length() > 64) {
                    return Result.error("订单请求标识过长");
                }
                idemBucket = redissonClient.getBucket("order:idem:" + userId + ":" + idempotencyKey);
                boolean acquired = idemBucket.trySet("LOCKED", 10, java.util.concurrent.TimeUnit.MINUTES);
                if (!acquired) {
                    String existingValue = idemBucket.get();
                    if (existingValue != null && !"LOCKED".equals(existingValue)) {
                        try {
                            Order existingOrder = getById(Long.valueOf(existingValue));
                            if (existingOrder != null && existingOrder.getMemberId().equals(userId)) {
                                log.info("拦截重复提交订单: userId={}, orderId={}", userId, existingOrder.getId());
                                return Result.success(buildOrderResult(existingOrder));
                            }
                        } catch (NumberFormatException ignored) {
                            // 非法缓存值按处理中处理
                        }
                    }
                    return Result.error("订单正在处理中，请勿重复提交");
                }
                idemAcquired = true;
            }

            // 地址、会员、优惠券互不依赖，提前并行查询（只读，不参与全局事务）
            CompletableFuture<MemberAddressDto> addressFuture =
                    supplyAsyncWithUser(() -> validateAddress(orderDto.getUserAddressId(), userId));
            CompletableFuture<MemberBasicDto> memberFuture =
                    supplyAsyncWithUser(() -> crmFeignService.getBasicById(userId).getData());
            CompletableFuture<List<CouponDto>> couponsFuture = orderDto.getCouponId() != null
                    ? supplyAsyncWithUser(() -> smsFeignService.listWholeByUserId(userId).getData())
                    : null;

            List<OrderItem> orderItems = new ArrayList<>();
            List<Cart> carts = new ArrayList<>();
            List<Long> skuIds = new ArrayList<>();
            List<Integer> quantities = new ArrayList<>();
            List<FreightCalcItem> freightItems = new ArrayList<>();
            BigDecimal totalAmount = BigDecimal.ZERO;
            BigDecimal totalFreightFee = BigDecimal.ZERO;
            CompletableFuture<Boolean> stockCheckFuture = null;

            if (CollUtil.isNotEmpty(orderDto.getCartIds())) {
                List<Long> distinctCartIds = orderDto.getCartIds().stream().distinct().toList();
                carts = cartService.lambdaQuery()
                        .in(Cart::getId, distinctCartIds)
                        .eq(Cart::getMemberId, userId)
                        .list();
                if (carts.size() != distinctCartIds.size()) {
                    return Result.error("购物车商品不存在或无权操作");
                }
                for (Cart cart : carts) {
                    if (cart.getQuantity() == null || cart.getQuantity() <= 0) {
                        return Result.error("商品数量必须大于0");
                    }
                    if (cart.getAmount() == null) {
                        return Result.error("商品金额计算失败");
                    }
                    totalAmount = totalAmount.add(cart.getAmount());
                    skuIds.add(cart.getSkuId());
                    quantities.add(cart.getQuantity());
                }
                try {
                    freightItems.addAll(buildFreightItems(carts));
                } catch (FreightException e) {
                    return Result.error(e.getMessage());
                }
                List<Long> checkSkuIds = List.copyOf(skuIds);
                List<Integer> checkQuantities = List.copyOf(quantities);
                stockCheckFuture = supplyAsyncWithUser(
                        () -> pmsFeignService.judgeStock(checkSkuIds, checkQuantities).getData());
                orderItems = BeanUtil.copyToList(carts, OrderItem.class);
                orderItems.forEach(orderItem -> orderItem.setId(null));
            } else if (orderDto.getSkuId() != null) {
                if (orderDto.getQuantity() == null || orderDto.getQuantity() <= 0) {
                    return Result.error("商品数量必须大于0");
                }
                SkuProductDto skuProduct = pmsFeignService.getProductBySkuId(orderDto.getSkuId()).getData();
                if (skuProduct == null) {
                    return Result.error("商品规格不存在");
                }
                if (skuProduct.getProductName() == null) {
                    return Result.error("商品不存在");
                }
                SkuStockDto skuStockDto = toSkuStockDto(skuProduct);
                ProductDto productDto = toProductDto(skuProduct);
                if (skuStockDto.getStock() == null || skuStockDto.getStock() < orderDto.getQuantity()) {
                    return Result.error("库存不足");
                }
                boolean flashActive = false;
                if (productDto.getPromotionType() != null && productDto.getPromotionType() == 4
                        && orderDto.getFlashPromotionId() != null && orderDto.getFlashPromotionSessionId() != null) {
                    Boolean flashStatus = smsFeignService.judgeFlashStatus(
                            productDto.getId(), orderDto.getFlashPromotionId(), orderDto.getFlashPromotionSessionId()).getData();
                    flashActive = Boolean.TRUE.equals(flashStatus);
                }
                BigDecimal amount = calculatePromotionAmount(productDto, skuStockDto, orderDto.getQuantity(), flashActive);
                totalAmount = amount;
                freightItems.add(new FreightCalcItem(productDto.getId(), productDto.getFreightId(),
                        productDto.getWeight(), orderDto.getQuantity()));

                OrderItem orderItem = new OrderItem();
                orderItem.setSkuId(skuStockDto.getId());
                orderItem.setSkuCode(skuStockDto.getSkuCode());
                orderItem.setProductId(skuStockDto.getProductId());
                orderItem.setProductSn(productDto.getProductSn());
                orderItem.setProductName(productDto.getName());
                orderItem.setSpecs(orderDto.getSpecs());
                orderItem.setQuantity(orderDto.getQuantity());
                orderItem.setCover(productDto.getCover());
                orderItem.setAmount(amount);
                orderItems.add(orderItem);
                skuIds.add(orderItem.getSkuId());
                quantities.add(orderItem.getQuantity());
            } else {
                return Result.error("订单商品信息不能为空");
            }

            MemberAddressDto address = await(addressFuture);
            if (address == null) {
                return Result.error("收货地址不存在或无权使用");
            }
            MemberBasicDto memberBasic = await(memberFuture);
            if (memberBasic == null) {
                return Result.error("用户不存在");
            }
            if (stockCheckFuture != null) {
                Boolean stockEnough = await(stockCheckFuture);
                if (!Boolean.TRUE.equals(stockEnough)) {
                    return Result.error("库存不足");
                }
            }

            FreightCalcResult freightResult;
            try {
                freightResult = freightService.calculate(freightItems, address.getProvince(), address.getCity(), totalAmount);
            } catch (FreightException e) {
                return Result.error(e.getMessage());
            }
            totalFreightFee = freightResult.getTotalAmount() == null
                    ? BigDecimal.ZERO : freightResult.getTotalAmount();

            Order order = new Order();
            order.setMemberId(userId);
            order.setMemberName(memberBasic.getNickname());
            order.setTotalAmount(totalAmount);
            order.setFreightAmount(totalFreightFee);
            order.setFreightDetail(JSONUtil.toJsonStr(freightResult));

            CouponDto couponDto = null;
            if (orderDto.getCouponId() != null) {
                List<CouponDto> mine = await(couponsFuture);
                couponDto = findUsableCoupon(mine, orderDto.getCouponId(), totalAmount);
                if (couponDto == null) {
                    return Result.error("优惠券不可用或未满足使用条件");
                }
                order.setCouponId(orderDto.getCouponId());
                order.setCouponAmount(couponDto.getAmount());
            }

            BigDecimal memberPoints = memberBasic.getPoints() == null
                    ? BigDecimal.ZERO : BigDecimal.valueOf(memberBasic.getPoints());
            BigDecimal usedPoints = BigDecimal.ZERO;
            if (orderDto.getUseIntegration() != null) {
                usedPoints = orderDto.getUseIntegration();
                if (usedPoints.compareTo(BigDecimal.ZERO) < 0) {
                    return Result.error("积分数量不能为负数");
                }
                if (usedPoints.compareTo(totalAmount.multiply(BigDecimal.valueOf(0.05))) > 0) {
                    return Result.error("积分超过使用限制");
                }
                if (memberPoints.compareTo(usedPoints) < 0) {
                    return Result.error("积分不足");
                }
                order.setPointAmount(usedPoints);
                order.setUsedPoints(usedPoints);
            }

            BigDecimal couponAmount = couponDto != null && couponDto.getAmount() != null
                    ? couponDto.getAmount() : BigDecimal.ZERO;
            BigDecimal payAmount = totalAmount.add(totalFreightFee).subtract(usedPoints).subtract(couponAmount);
            if (payAmount.compareTo(BigDecimal.ZERO) < 0) {
                payAmount = BigDecimal.ZERO;
            }
            order.setPayAmount(payAmount);
            order.setPointsReceive(totalAmount.multiply(BigDecimal.valueOf(0.02)).setScale(2, RoundingMode.HALF_UP));
            order.setStatus((byte) 0);
            order.setConfirmStatus((byte) 0);
            order.setPayType((byte) 0);
            order.setOrderSn(UUID.randomUUID().toString().replace("-", ""));
            order.setReceiverName(address.getUserName());
            order.setReceiverPhone(address.getPhone());
            order.setReceiverPostCode(address.getPostCode());
            order.setReceiverProvince(address.getProvince());
            order.setReceiverCity(address.getCity());
            order.setReceiverRegion(address.getRegion());
            order.setReceiverDetailAddress(address.getDetailAddress());
            order.setAutoConfirmDay(15);

            // 所有校验通过后，远程扣减与本地落库并行执行，减少串行远程调用耗时
            String xid = RootContext.getXID();
            String userType = UserHolder.getUserType();
            if (usedPoints.compareTo(BigDecimal.ZERO) > 0) {
                BigDecimal remainPoints = memberPoints.subtract(usedPoints);
                pendingWrites.add(runRemoteWrite(xid, userId, userType,
                        () -> crmFeignService.updatePoints(userId, remainPoints), "扣减积分失败"));
            }
            if (orderDto.getCouponId() != null) {
                Long couponId = orderDto.getCouponId();
                pendingWrites.add(runRemoteWrite(xid, userId, userType,
                        () -> smsFeignService.subtract(userId, couponId), "扣减优惠券失败"));
            }
            List<Long> writeSkuIds = List.copyOf(skuIds);
            List<Integer> writeQuantities = List.copyOf(quantities);
            pendingWrites.add(runRemoteWrite(xid, userId, userType,
                    () -> pmsFeignService.updateStock(writeSkuIds, writeQuantities, 0), "扣减库存失败"));

            save(order);
            String orderSn = order.getOrderSn();
            orderItems.forEach(orderItem -> {
                orderItem.setId(null);
                orderItem.setOrderId(order.getId());
                orderItem.setOrderSn(orderSn);
            });
            orderItemService.saveBatch(orderItems);

            if (CollUtil.isNotEmpty(orderDto.getCartIds())) {
                cartService.lambdaUpdate()
                        .eq(Cart::getMemberId, userId)
                        .in(Cart::getId, orderDto.getCartIds())
                        .remove();
                cartService.evictCache(userId);
            }

            Long orderId = order.getId();
            pendingWrites.add(CompletableFuture.runAsync(
                    () -> rabbitTemplate.convertAndSend("delay.exchange", "delay.key", orderId), ioExecutor));
            for (CompletableFuture<Void> future : pendingWrites) {
                await(future);
            }

            if (idemAcquired) {
                idemBucket.set(String.valueOf(order.getId()), 10, java.util.concurrent.TimeUnit.MINUTES);
                orderCreated = true;
            }
            return Result.success(buildOrderResult(order, orderItems));
        } catch (InterruptedException e) {
            log.error("获取锁被中断", e);
            Thread.currentThread().interrupt();
            return Result.error("订单处理中，请稍后重试");
        } catch (Exception e) {
            // 等待在途异步分支结束，避免全局回滚时仍有分支在注册
            for (CompletableFuture<Void> future : pendingWrites) {
                try {
                    future.join();
                } catch (Exception ignored) {
                    // 忽略，保留原始异常
                }
            }
            log.error("生成订单异常", e);
            // 抛出异常以触发 Seata 全局事务回滚
            throw new RuntimeException("生成订单失败: " + e.getMessage(), e);
        } finally {
            if (idemAcquired && !orderCreated && idemBucket != null) {
                try {
                    idemBucket.delete();
                } catch (Exception e) {
                    log.warn("清理下单幂等键失败: {}", e.getMessage());
                }
            }
            if (locked && lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }
    }

    /**
     * 构造下单结果
     */
    private Map<String, Object> buildOrderResult(Order order) {
        List<OrderItem> orderItems = orderItemService.lambdaQuery()
                .eq(OrderItem::getOrderId, order.getId())
                .list();
        return buildOrderResult(order, orderItems);
    }

    private Map<String, Object> buildOrderResult(Order order, List<OrderItem> orderItems) {
        Map<String, Object> map = new HashMap<>();
        map.put("order", order);
        map.put("orderItems", orderItems);
        if (CollUtil.isNotEmpty(orderItems)) {
            map.put("orderItem", orderItems.get(0));
        }
        return map;
    }

    private MemberAddressDto validateAddress(Long addressId, Long userId) {
        if (addressId == null) {
            return null;
        }
        MemberAddressDto address = crmFeignService.getMemberAddressById(addressId).getData();
        if (address == null) {
            return null;
        }
        if (address.getUserId() != null && !address.getUserId().equals(userId)) {
            return null;
        }
        return address;
    }

    /**
     * 从用户已拥有的全场优惠券中筛选当前订单可用的优惠券
     * <p>
     * 直接复用 listWholeByUserId 的返回结果，避免再额外查询一次优惠券详情
     * </p>
     */
    private CouponDto findUsableCoupon(List<CouponDto> mine, Long couponId, BigDecimal totalAmount) {
        if (CollUtil.isEmpty(mine) || couponId == null) {
            return null;
        }
        LocalDateTime now = LocalDateTime.now();
        return mine.stream()
                .filter(item -> couponId.equals(item.getId()))
                .filter(item -> item.getUseScope() != null && item.getUseScope() == 0)
                .filter(item -> item.getCount() != null && item.getCount() > 0)
                .filter(item -> item.getBeginTime() == null || !now.isBefore(item.getBeginTime()))
                .filter(item -> item.getEndTime() == null || !now.isAfter(item.getEndTime()))
                .filter(item -> item.getUseThreshold() == null || totalAmount.compareTo(item.getUseThreshold()) >= 0)
                .findFirst()
                .orElse(null);
    }

    private <T> CompletableFuture<T> supplyAsyncWithUser(Supplier<T> supplier) {
        Long userId = UserHolder.getUserId();
        String userType = UserHolder.getUserType();
        return CompletableFuture.supplyAsync(() -> {
            Long prevUserId = UserHolder.getUserId();
            String prevUserType = UserHolder.getUserType();
            UserHolder.setUserId(userId);
            UserHolder.setUserType(userType);
            try {
                return supplier.get();
            } finally {
                restoreUser(prevUserId, prevUserType);
            }
        }, ioExecutor);
    }

    /**
     * 异步执行远程写操作，并将当前线程的 Seata XID 绑定到工作线程，
     * 确保远程分支加入同一个全局事务，失败时可随主事务一起回滚
     */
    private CompletableFuture<Void> runRemoteWrite(String xid, Long userId, String userType,
                                                   Supplier<Result<?>> action, String errorMessage) {
        return CompletableFuture.runAsync(() -> {
            Long prevUserId = UserHolder.getUserId();
            String prevUserType = UserHolder.getUserType();
            String prevXid = RootContext.getXID();
            if (xid != null) {
                RootContext.bind(xid);
            }
            UserHolder.setUserId(userId);
            UserHolder.setUserType(userType);
            try {
                requireSuccess(action.get(), errorMessage);
            } finally {
                restoreUser(prevUserId, prevUserType);
                if (xid != null) {
                    if (prevXid == null) {
                        RootContext.unbind();
                    } else {
                        RootContext.bind(prevXid);
                    }
                }
            }
        }, ioExecutor);
    }

    /**
     * 恢复线程原有的用户上下文（线程池拒绝策略回退到调用线程时避免清空主线程上下文）
     */
    private void restoreUser(Long userId, String userType) {
        if (userId == null) {
            UserHolder.remove();
        } else {
            UserHolder.setUserId(userId);
            UserHolder.setUserType(userType);
        }
    }

    private <T> T await(CompletableFuture<T> future) {
        try {
            return future.join();
        } catch (CompletionException e) {
            Throwable cause = e.getCause();
            if (cause instanceof RuntimeException runtimeException) {
                throw runtimeException;
            }
            throw new RuntimeException(cause == null ? e.getMessage() : cause.getMessage(), cause);
        }
    }

    private BigDecimal calculatePromotionAmount(ProductDto productDto, SkuStockDto skuStockDto, int quantity, boolean flashActive) {
        BigDecimal basePrice = skuStockDto.getPrice();
        BigDecimal quantityValue = BigDecimal.valueOf(quantity);
        BigDecimal amount = basePrice.multiply(quantityValue);
        Byte type = productDto.getPromotionType();
        if (type == null) {
            return amount;
        }
        return switch (type) {
            case 1 -> skuStockDto.getPromotionPrice() != null
                    ? skuStockDto.getPromotionPrice().multiply(quantityValue) : amount;
            case 2 -> {
                List<LadderDto> ladderList = smsFeignService.listLadderByProductId(productDto.getId()).getData();
                LadderDto ladderDto = CollUtil.isEmpty(ladderList) ? null : ladderList.stream()
                        .filter(item -> item.getProductCount() != null && quantity >= item.getProductCount())
                        .max(Comparator.comparing(LadderDto::getProductCount))
                        .orElse(null);
                yield (ladderDto != null && ladderDto.getDiscount() != null)
                        ? basePrice.multiply(quantityValue.multiply(ladderDto.getDiscount())) : amount;
            }
            case 3 -> {
                List<FullReductionDto> fullReductionList = smsFeignService.listFullReductionByProductId(productDto.getId()).getData();
                FullReductionDto fullReductionDto = CollUtil.isEmpty(fullReductionList) ? null : fullReductionList.stream()
                        .filter(item -> item.getFullPrice() != null && amount.compareTo(item.getFullPrice()) >= 0)
                        .max(Comparator.comparing(FullReductionDto::getFullPrice))
                        .orElse(null);
                yield (fullReductionDto != null && fullReductionDto.getReducePrice() != null)
                        ? amount.subtract(fullReductionDto.getReducePrice()).max(BigDecimal.ZERO) : amount;
            }
            case 4 -> (flashActive && skuStockDto.getPromotionPrice() != null)
                    ? skuStockDto.getPromotionPrice().multiply(quantityValue) : amount;
            default -> amount;
        };
    }

    private SkuStockDto toSkuStockDto(SkuProductDto skuProduct) {
        SkuStockDto skuStockDto = new SkuStockDto();
        skuStockDto.setId(skuProduct.getSkuId());
        skuStockDto.setSkuCode(skuProduct.getSkuCode());
        skuStockDto.setProductId(skuProduct.getProductId());
        skuStockDto.setPrice(skuProduct.getPrice());
        skuStockDto.setStock(skuProduct.getStock());
        skuStockDto.setPicture(skuProduct.getPicture());
        skuStockDto.setPromotionPrice(skuProduct.getPromotionPrice());
        return skuStockDto;
    }

    private ProductDto toProductDto(SkuProductDto skuProduct) {
        ProductDto productDto = new ProductDto();
        productDto.setId(skuProduct.getProductId());
        productDto.setProductSn(skuProduct.getProductSn());
        productDto.setName(skuProduct.getProductName());
        productDto.setCover(skuProduct.getCover());
        productDto.setFreightId(skuProduct.getFreightId());
        productDto.setWeight(skuProduct.getWeight());
        productDto.setPromotionType(skuProduct.getPromotionType());
        return productDto;
    }

    /**
     * 根据购物车商品实时读取商品运费模板与重量，构建运费计算项（不信任购物车里的旧运费快照）
     */
    private List<FreightCalcItem> buildFreightItems(List<Cart> carts) {
        Map<Long, ProductDto> productCache = new HashMap<>();
        List<FreightCalcItem> items = new ArrayList<>();
        for (Cart cart : carts) {
            if (cart.getProductId() == null || cart.getQuantity() == null || cart.getQuantity() <= 0) {
                continue;
            }
            ProductDto productDto = productCache.get(cart.getProductId());
            if (productDto == null) {
                productDto = pmsFeignService.getProductById(cart.getProductId()).getData();
                if (productDto == null) {
                    throw new FreightException("商品信息不存在，无法计算运费");
                }
                productCache.put(cart.getProductId(), productDto);
            }
            items.add(new FreightCalcItem(cart.getProductId(), productDto.getFreightId(),
                    productDto.getWeight(), cart.getQuantity()));
        }
        return items;
    }

    private void requireSuccess(Result<?> result, String message) {
        if (result == null || !"200".equals(result.getCode())) {
            throw new RuntimeException(message + (result != null && result.getMessage() != null ? ": " + result.getMessage() : ""));
        }
    }

    /**
     * 更新订单信息（管理员）
     * <p>
     * 更新订单和订单项的详细信息
     * </p>
     *
     * @param orderDetailDto 订单详细信息
     * @return 操作结果
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> updateOrder(OrderDetailDto orderDetailDto) {
        if (getById(orderDetailDto.getId()) == null) {
            return Result.error("订单不存在");
        }
        updateById(BeanUtil.copyProperties(orderDetailDto, Order.class));
        if (CollUtil.isNotEmpty(orderDetailDto.getOrderItemList())) {
            List<OrderItem> orderItems = new ArrayList<>();
            for (OrderItemDto itemDto : orderDetailDto.getOrderItemList()) {
                OrderItem item = BeanUtil.copyProperties(itemDto, OrderItem.class);
                if (itemDto.getProductPicture() != null) {
                    item.setCover(itemDto.getProductPicture());
                }
                orderItems.add(item);
            }
            orderItemService.updateBatchById(orderItems);
        }
        return Result.success();
    }

    /**
     * 查询购买过指定商品的会员ID列表
     * <p>
     * 查询所有购买过指定商品且订单已完成（状态=3）的用户ID
     * </p>
     *
     * @param id 商品ID
     * @return 会员ID列表
     */
    @Override
    public List<Long> listWhoBought(Long id) {
        // 查询包含该商品的所有订单ID
        List<Long> orderIds = orderItemService
                .lambdaQuery()
                .eq(OrderItem::getProductId, id)
                .list()
                .stream()
                .map(OrderItem::getOrderId)
                .toList();

        if (CollUtil.isEmpty(orderIds)) {
            return Collections.emptyList();
        }
        // 查询已完成的订单对应的会员ID
        return lambdaQuery()
                .in(Order::getId, orderIds)
                .eq(Order::getStatus, 3)  // 状态=3表示已完成
                .list()
                .stream()
                .map(Order::getMemberId)
                .distinct()
                .toList();
    }

    /**
     * 取消订单（用户操作）
     * <p>
     * 流程：
     * 1. 验证订单存在且属于当前用户
     * 2. 验证订单状态为待付款（状态=0）
     * 3. 更新订单状态为已取消（状态=4）
     * 4. 恢复商品库存
     * 5. 退回使用的积分
     * 6. 退回使用的优惠券
     * </p>
     *
     * @param id 订单ID
     * @return 操作结果
     */
    @Override
    @GlobalTransactional
    public Result<Void> cancelOrder(Long id) {
        Order order = getById(id);
        Long userId = UserHolder.getUserId();

        if (order == null)
            return Result.error("订单不存在");

        if (!order.getMemberId().equals(userId))
            return Result.error("订单不是你的");

        if (order.getStatus() != 0)
            return Result.error("只有待付款可以取消");

        boolean updated = lambdaUpdate()
                .eq(Order::getId, id)
                .eq(Order::getMemberId, userId)
                .eq(Order::getStatus, (byte) 0)
                .set(Order::getStatus, (byte) 4)
                .update();
        if (!updated) {
            return Result.error("订单状态已变更，取消失败");
        }

        restoreOrderResources(order);
        return Result.success();
    }

    private void restoreOrderResources(Order order) {
        List<OrderItem> orderItems = orderItemService.lambdaQuery().eq(OrderItem::getOrderId, order.getId()).list();
        if (CollUtil.isNotEmpty(orderItems)) {
            List<Long> skuIds = orderItems.stream().map(OrderItem::getSkuId).toList();
            List<Integer> countIds = orderItems.stream().map(OrderItem::getQuantity).toList();
            requireSuccess(pmsFeignService.updateStock(skuIds, countIds, 1), "恢复库存失败");
        }
        if (order.getUsedPoints() != null && order.getUsedPoints().compareTo(BigDecimal.ZERO) > 0) {
            requireSuccess(crmFeignService.addPoints(order.getMemberId(), order.getUsedPoints()), "退回积分失败");
        }
        if (order.getCouponId() != null) {
            requireSuccess(smsFeignService.add(order.getMemberId(), order.getCouponId()), "退回优惠券失败");
        }
    }

    /**
     * 系统取消订单
     * <p>
     * 定时任务调用，取消超时未支付的订单
     * 取消逻辑与用户取消订单相同，但不需要验证权限
     * </p>
     *
     * @param id 订单ID
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancelOrderSystem(Long id) {
        Order order = getById(id);

        if (order == null)
            return;

        if (order.getStatus() != 0)
            return;

        boolean updated = lambdaUpdate()
                .eq(Order::getId, id)
                .eq(Order::getStatus, (byte) 0)
                .set(Order::getStatus, (byte) 4)
                .update();
        if (!updated) {
            return;
        }
        restoreOrderResources(order);
    }

    /**
     * 分页查询用户订单（按状态筛选）
     * <p>
     * 根据订单状态分页查询当前用户的订单列表
     * 每页15条，按创建时间倒序排列
     * </p>
     *
     * @param current 当前页码
     * @param status  订单状态（可选）
     * @return 订单列表
     */
    @Override
    public Result<com.dongd.oms.pojo.vo.OrderStatusCountVo> getUserOrderStatusCount() {
        com.dongd.oms.pojo.vo.OrderStatusCountVo vo = new com.dongd.oms.pojo.vo.OrderStatusCountVo();
        List<Map<String, Object>> rows = baseMapper.selectMaps(
                new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<Order>()
                        .select("status", "count(*) as cnt")
                        .eq("member_id", UserHolder.getUserId())
                        .in("status", 0, 1, 2)
                        .groupBy("status")
        );
        if (rows != null) {
            for (Map<String, Object> row : rows) {
                Object statusObj = row.get("status");
                Object cntObj = row.get("cnt");
                if (statusObj == null || cntObj == null) continue;
                int status = ((Number) statusObj).intValue();
                long cnt = ((Number) cntObj).longValue();
                switch (status) {
                    case 0 -> vo.setPendingPayment(cnt);
                    case 1 -> vo.setPendingShipment(cnt);
                    case 2 -> vo.setShipped(cnt);
                    default -> { }
                }
            }
        }
        return Result.success(vo);
    }

    @Override
    public Result<List<OrderDetail>> getUserOrderPage(Long current, Byte status) {
        long pageNo = current == null || current < 1 ? 1 : current;
        List<Order> orderList = lambdaQuery()
                .eq(Order::getMemberId, UserHolder.getUserId())
                .eq(status != null, Order::getStatus, status)
                .orderByDesc(Order::getCreateTime)
                .page(new Page<>(pageNo, 15))
                .getRecords();
        if (CollUtil.isEmpty(orderList))
            return Result.success(Collections.emptyList());
        List<OrderDetail> orderDetailList = BeanUtil.copyToList(orderList, OrderDetail.class);
        orderDetailList.forEach(orderDetail -> orderDetail.setOrderItemList(new ArrayList<>()));

        // 通过orderId查询订单项（不能用listByIds，因为那是通过主键id查询）
        List<OrderItem> orderItems = orderItemService.lambdaQuery()
                .in(OrderItem::getOrderId, orderList.stream().map(Order::getId).toList())
                .list();
        if (CollUtil.isEmpty(orderItems))
            return Result.success(orderDetailList);  // 没有订单项也返回订单列表
        // 使用Map分组，将时间复杂度从O(n*m)优化到O(n)
        Map<Long, List<OrderItem>> orderItemMap = orderItems.stream()
                .collect(java.util.stream.Collectors.groupingBy(OrderItem::getOrderId));
        orderDetailList.forEach(orderDetail ->
                orderDetail.setOrderItemList(orderItemMap.getOrDefault(orderDetail.getId(), new ArrayList<>()))
        );

        return Result.success(orderDetailList);
    }

    /**
     * 根据ID查询订单详情
     * <p>
     * 查询订单的详细信息，包括订单项
     * 需要验证订单归属，用户只能查询自己的订单，管理员可以查询所有订单
     * </p>
     *
     * @param id 订单ID
     * @return 订单详情
     */
    @Override
    public Result<OrderDetail> getOrderDetailById(Long id) {
        Order order = getById(id);
        if (order == null) {
            return Result.error("订单不存在");
        }

        // 验证订单归属
        Long currentUserId = UserHolder.getUserId();
        String userType = UserHolder.getUserType();
        if (!"admin".equals(userType) && !order.getMemberId().equals(currentUserId)) {
            return Result.error("无权访问此订单");
        }

        List<OrderItem> orderItems = orderItemService.lambdaQuery().eq(OrderItem::getOrderId, order.getId()).list();
        OrderDetail orderDetail = BeanUtil.copyProperties(order, OrderDetail.class);
        orderDetail.setOrderItemList(orderItems);
        orderDetail.setOrderReturnInfo(findLatestOrderReturn(order));
        if (StrUtil.isNotBlank(order.getFreightDetail())) {
            try {
                orderDetail.setFreightDetailInfo(JSONUtil.toBean(order.getFreightDetail(), FreightCalcResult.class));
            } catch (Exception e) {
                log.warn("解析订单运费明细失败, orderId={}: {}", order.getId(), e.getMessage());
            }
        }

        return Result.success(orderDetail);
    }

    /**
     * 查询订单最新一条退货记录
     * <p>
     * 兼容历史数据中 order_return.order_id 与订单号不一致的情况，同时按 order_id 与 order_sn 匹配
     * </p>
     */
    private OrderReturn findLatestOrderReturn(Order order) {
        if (order == null) {
            return null;
        }
        com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<OrderReturn> wrapper =
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<>();
        wrapper.eq(OrderReturn::getMemberId, order.getMemberId());
        if (StrUtil.isNotBlank(order.getOrderSn())) {
            Long orderId = order.getId();
            String orderSn = order.getOrderSn();
            wrapper.and(w -> w.eq(OrderReturn::getOrderId, orderId)
                    .or()
                    .eq(OrderReturn::getOrderSn, orderSn));
        } else {
            wrapper.eq(OrderReturn::getOrderId, order.getId());
        }
        wrapper.orderByDesc(OrderReturn::getCreateTime)
                .orderByDesc(OrderReturn::getId)
                .last("limit 1");
        return orderReturnMapper.selectOne(wrapper);
    }

    /**
     * 查询订单物流信息
     */
    @Override
    public Result<LogisticsDto> getOrderLogistics(Long id) {
        Order order = getById(id);
        if (order == null) {
            return Result.error("订单不存在");
        }
        Long currentUserId = UserHolder.getUserId();
        String userType = UserHolder.getUserType();
        if (!"admin".equals(userType) && (currentUserId == null || !order.getMemberId().equals(currentUserId))) {
            return Result.error("无权访问此订单");
        }

        LogisticsDto logistics = new LogisticsDto();
        logistics.setOrderId(order.getId());
        logistics.setOrderSn(order.getOrderSn());
        logistics.setDeliveryCompany(order.getDeliveryCompany());
        logistics.setDeliverySn(order.getDeliverySn());
        logistics.setDeliveryTime(order.getDeliveryTime());
        logistics.setReceiveTime(order.getReceiveTime());

        List<OrderDelivery> records = orderDeliveryMapper.selectList(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<OrderDelivery>()
                        .eq(OrderDelivery::getOrderId, id)
                        .orderByAsc(OrderDelivery::getDeliveryTime)
                        .orderByAsc(OrderDelivery::getId));
        for (OrderDelivery record : records) {
            logistics.getTraces().add(new LogisticsDto.Trace(record.getDeliveryTime(),
                    "商品已由" + record.getDeliveryCompany() + "发出，运单号 " + record.getDeliverySn()));
        }
        if (logistics.getTraces().isEmpty() && order.getDeliveryTime() != null) {
            logistics.getTraces().add(new LogisticsDto.Trace(order.getDeliveryTime(),
                    "商品已由" + order.getDeliveryCompany() + "发出，运单号 " + order.getDeliverySn()));
        }
        boolean hasDeliveryInfo = StrUtil.isNotBlank(order.getDeliverySn())
                || StrUtil.isNotBlank(order.getDeliveryCompany())
                || order.getDeliveryTime() != null;
        if (order.getStatus() != null && order.getStatus() >= 3 && order.getReceiveTime() != null) {
            logistics.getTraces().add(new LogisticsDto.Trace(order.getReceiveTime(), "包裹已签收"));
        } else if (order.getStatus() != null && order.getStatus() == 2 && hasDeliveryInfo) {
            LocalDateTime lastTime = order.getDeliveryTime() != null
                    ? order.getDeliveryTime()
                    : (order.getUpdateTime() != null ? order.getUpdateTime() : order.getCreateTime());
            if (lastTime != null) {
                logistics.getTraces().add(new LogisticsDto.Trace(lastTime, "包裹运输中"));
            }
        }
        // 最新轨迹在前，便于前端高亮展示
        Collections.reverse(logistics.getTraces());
        return Result.success(logistics);
    }

    /**
     * 确认收货
     * <p>
     * 用户确认收货，订单状态更新为已完成（状态=3）
     * 只有待收货状态（状态=2）的订单可以确认收货
     * </p>
     *
     * @param id 订单ID
     * @return 操作结果
     */
    @Override
    public Result<Void> confirmReceived(Long id) {
        Order order = getById(id);

        if (order == null)
            return Result.error("订单不存在");

        if (!order.getMemberId().equals(UserHolder.getUserId()))
            return Result.error("订单不是你的");

        if (order.getStatus() != 2)
            return Result.error("只有待收货可以确认收货");

        // 更新订单状态为已完成
        order.setStatus((byte) 3);
        order.setConfirmStatus((byte) 1);
        order.setReceiveTime(LocalDateTime.now());

        boolean updated = lambdaUpdate()
                .eq(Order::getId, id)
                .eq(Order::getStatus, (byte) 2)
                .set(Order::getStatus, (byte) 3)
                .set(Order::getConfirmStatus, (byte) 1)
                .set(Order::getReceiveTime, LocalDateTime.now())
                .update();
        if (updated && order.getPointsReceive() != null && order.getPointsReceive().compareTo(BigDecimal.ZERO) > 0) {
            try {
                crmFeignService.addPoints(order.getMemberId(), order.getPointsReceive());
            } catch (Exception e) {
                log.warn("发放订单积分失败: orderId={}, error={}", id, e.getMessage());
            }
        }

        return updated ? Result.success() : Result.error("订单状态已变更");
    }

    /**
     * 删除订单（用户操作）
     * <p>
     * 用户删除已取消或已完成的订单（软删除）
     * 只有已完成（状态=3）、已取消（状态=4）或已关闭（状态=5）的订单可以删除
     * </p>
     *
     * @param id 订单ID
     * @return 操作结果
     */
    @Override
    public Result<Void> deleteById(Long id) {
        Order order = getById(id);

        if (order == null)
            return Result.error("订单不存在");

        if (!order.getMemberId().equals(UserHolder.getUserId()))
            return Result.error("订单不是你的");

        // 只有已完成、已取消或已关闭的订单可以删除
        if (order.getStatus() != 3 && order.getStatus() != 4 && order.getStatus() != 5)
            return Result.error("当前状态不可删除");

        // 删除订单和订单项
        removeById(id);
        orderItemService.lambdaUpdate().eq(OrderItem::getOrderId, id).remove();

        return Result.success();
    }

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
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void paySuccessByOrderSn(String orderSn, Byte payType, String tradeNo) {
        if (orderSn == null || orderSn.isBlank()) {
            return;
        }
        Order order = lambdaQuery()
                .eq(Order::getOrderSn, orderSn)
                .one();
        if (order == null) {
            log.warn("支付成功处理失败，订单不存在: orderSn={}", orderSn);
            return;
        }
        if (order.getStatus() != 0) {
            log.info("支付成功处理跳过，订单状态已变更: orderSn={}, status={}", orderSn, order.getStatus());
            if (order.getStatus() == 4) {
                log.error("订单已关闭但收到支付成功通知，需人工核对退款: orderSn={}, payType={}, tradeNo={}",
                        orderSn, payType, tradeNo);
            }
            return;
        }
        Byte finalPayType = payType != null && (payType == 1 || payType == 2) ? payType : (byte) 1;
        boolean updated = lambdaUpdate()
                .eq(Order::getId, order.getId())
                .eq(Order::getStatus, (byte) 0)
                .set(Order::getStatus, (byte) 1)
                .set(Order::getPayTime, LocalDateTime.now())
                .set(Order::getPayType, finalPayType)
                .set(Order::getTradeNo, tradeNo)
                .update();
        if (updated) {
            log.info("订单支付成功: orderSn={}, payType={}, tradeNo={}", orderSn, finalPayType, tradeNo);
        }
    }

    /**
     * 分页查询订单（管理员）
     * <p>
     * 管理员查询所有订单列表
     * 每页10条，按创建时间倒序排列
     * </p>
     *
     * @param current 当前页码
     * @return 订单列表
     */
    @Override
    public List<Order> pageOrder(Long current) {
        long pageNo = current == null || current < 1 ? 1 : current;
        return lambdaQuery().orderByDesc(Order::getCreateTime).page(new Page<>(pageNo, 10)).getRecords();
    }

    @Override
    public PageResult<Order> adminPage(Long current, Long size, Byte status, String orderSn) {
        long pageNo = current == null || current < 1 ? 1 : current;
        long pageSize = size == null || size < 1 ? 10 : Math.min(size, 100);
        Page<Order> page = lambdaQuery()
                .eq(status != null, Order::getStatus, status)
                .like(StrUtil.isNotBlank(orderSn), Order::getOrderSn, orderSn)
                .orderByDesc(Order::getCreateTime)
                .page(new Page<>(pageNo, pageSize));
        return new PageResult<>(page.getTotal(), page.getRecords());
    }

    @Override
    public Map<String, Long> countStats() {
        Map<String, Long> stats = new LinkedHashMap<>();
        stats.put("total", lambdaQuery().count());
        for (int status = 0; status <= 5; status++) {
            byte s = (byte) status;
            stats.put("status" + status, lambdaQuery().eq(Order::getStatus, s).count());
        }
        return stats;
    }

    /**
     * 批量发货
     * <p>
     * 管理员批量设置订单的物流信息
     * 订单状态更新为待收货（状态=2）
     * </p>
     *
     * @param deliveryDTOList 发货信息列表
     * @return 操作结果
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> deliveryBatch(List<DeliveryDto> deliveryDTOList) {
        if (CollUtil.isEmpty(deliveryDTOList)) {
            return Result.error("发货信息不能为空");
        }
        // 先完成全部校验，避免部分订单更新后才发现后续数据非法
        Map<Long, Order> orderMap = new LinkedHashMap<>();
        Map<Long, DeliveryDto> validList = new LinkedHashMap<>();
        for (DeliveryDto deliveryDto : deliveryDTOList) {
            if (deliveryDto == null || deliveryDto.getOrderId() == null) {
                return Result.error("订单id不能为空");
            }
            String company = StrUtil.trimToNull(deliveryDto.getDeliveryCompany());
            String sn = StrUtil.trimToNull(deliveryDto.getDeliverySn());
            if (company == null) {
                return Result.error("物流公司不能为空: " + deliveryDto.getOrderId());
            }
            if (sn == null || !sn.matches("^[A-Za-z0-9-]{4,40}$")) {
                return Result.error("物流单号格式不正确: " + deliveryDto.getOrderId());
            }
            if (orderMap.containsKey(deliveryDto.getOrderId())) {
                return Result.error("同一订单不能重复发货: " + deliveryDto.getOrderId());
            }
            Order order = getById(deliveryDto.getOrderId());
            if (order == null) {
                return Result.error("订单不存在: " + deliveryDto.getOrderId());
            }
            if (order.getStatus() == 2 && company.equals(order.getDeliveryCompany()) && sn.equals(order.getDeliverySn())) {
                // 幂等：相同物流信息重复提交直接跳过
                orderMap.put(order.getId(), order);
                continue;
            }
            if (order.getStatus() != 1) {
                return Result.error("只有待发货订单可以发货: " + deliveryDto.getOrderId());
            }
            deliveryDto.setDeliveryCompany(company);
            deliveryDto.setDeliverySn(sn);
            orderMap.put(order.getId(), order);
            validList.put(order.getId(), deliveryDto);
        }

        LocalDateTime now = LocalDateTime.now();
        Long operatorId = UserHolder.getUserId();
        for (DeliveryDto deliveryDto : validList.values()) {
            Order order = orderMap.get(deliveryDto.getOrderId());
            boolean updated = lambdaUpdate()
                    .eq(Order::getId, order.getId())
                    .eq(Order::getStatus, (byte) 1)
                    .set(Order::getDeliveryCompany, deliveryDto.getDeliveryCompany())
                    .set(Order::getDeliverySn, deliveryDto.getDeliverySn())
                    .set(Order::getDeliveryTime, now)
                    .set(Order::getStatus, (byte) 2)
                    .update();
            if (!updated) {
                return Result.error("订单状态已变更: " + deliveryDto.getOrderId());
            }
            OrderDelivery record = new OrderDelivery();
            record.setOrderId(order.getId());
            record.setOrderSn(order.getOrderSn());
            record.setDeliveryCompany(deliveryDto.getDeliveryCompany());
            record.setDeliverySn(deliveryDto.getDeliverySn());
            record.setDeliveryTime(now);
            record.setOperatorId(operatorId);
            orderDeliveryMapper.insert(record);
        }
        return Result.success();
    }

    /**
     * 批量关闭订单
     * <p>
     * 管理员批量取消订单
     * 订单状态更新为已关闭（状态=5）
     * </p>
     *
     * @param ids 订单ID列表
     * @return 操作结果
     */
    @Override
    @GlobalTransactional
    public Result<Void> closeBatch(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return Result.error("订单id不能为空");
        }
        List<Order> orders = listByIds(ids);
        for (Order order : orders) {
            if (order.getStatus() == 0) {
                boolean updated = lambdaUpdate()
                        .eq(Order::getId, order.getId())
                        .eq(Order::getStatus, (byte) 0)
                        .set(Order::getStatus, (byte) 4)
                        .update();
                if (updated) {
                    restoreOrderResources(order);
                }
            } else if (order.getStatus() == 1 || order.getStatus() == 2) {
                // 已支付订单关闭前需要退款，此处仅允许待付款订单批量关闭
                return Result.error("已支付订单不能直接关闭，请走退款流程: " + order.getId());
            } else {
                boolean updated = lambdaUpdate()
                        .eq(Order::getId, order.getId())
                        .eq(Order::getStatus, order.getStatus())
                        .set(Order::getStatus, (byte) 4)
                        .update();
                if (!updated) {
                    return Result.error("订单状态已变更: " + order.getId());
                }
            }
        }
        return Result.success();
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
    @Override
    public List<UserOwnedSkuDto> getUserOwnedSkus() {
        Long userId = UserHolder.getUserId();
        return orderItemMapper.getUserOwnedSkuList(userId);
    }
}
