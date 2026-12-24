package com.dongd.ai.agent.service;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.dongd.ai.feign.OmsFeignService;
import com.dongd.ai.feign.PmsFeignService;
import com.dongd.common.pojo.dto.oms.LogisticsDto;
import com.dongd.common.pojo.dto.oms.OrderDetailDto;
import com.dongd.common.pojo.dto.oms.OrderItemDto;
import com.dongd.common.pojo.dto.pms.ProductDto;
import com.dongd.common.util.Result;
import com.dongd.common.util.UserHolder;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * <p>
 * AI 客服工具集(供大模型通过 Tool Calling 调用)
 * </p>
 *
 * @author Ascence
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CustomerServiceTools {

    private final PmsFeignService pmsFeignService;
    private final OmsFeignService omsFeignService;

    /**
     * 查询商品信息
     */
    @Tool(description = "根据商品ID查询商品详细信息,返回商品名称、价格、促销价、副标题、描述等信息")
    public String queryProduct(@ToolParam(description = "商品ID") Long productId) {
        if (productId == null) {
            return "商品ID不能为空";
        }

        try {
            Result<ProductDto> result = pmsFeignService.getProductById(productId);
            if (result == null || !"200".equals(result.getCode()) || result.getData() == null) {
                log.warn("查询商品失败: productId={}, message={}", productId, result == null ? null : result.getMessage());
                return "未查询到该商品";
            }

            ProductDto p = result.getData();
            Map<String, Object> summary = new LinkedHashMap<>();
            summary.put("商品ID", p.getId());
            summary.put("商品名称", p.getName());
            summary.put("副标题", p.getSubTitle());
            summary.put("价格", p.getPrice());
            summary.put("促销价", p.getPromotionPrice());
            summary.put("描述", p.getDescription());
            summary.put("状态", p.getStatus() != null && p.getStatus() == 1 ? "上架" : "下架");

            log.info("AI客服查询商品: productId={}", productId);
            return JSONUtil.toJsonStr(summary);
        } catch (Exception e) {
            log.error("AI客服查询商品异常: productId={}", productId, e);
            return "商品服务暂时不可用，请稍后重试";
        }
    }

    /**
     * 查询当前用户订单列表
     */
    @Tool(description = "查询当前登录用户的订单列表,可按订单状态筛选。status:0-待付款 1-待发货 2-已发货(待收货) 3-已完成 4-已关闭,不传则查全部")
    public String queryMyOrders(@ToolParam(description = "订单状态,可空", required = false) Integer status,
                                @ToolParam(description = "页码,默认1", required = false) Integer page,
                                ToolContext toolContext) {
        Long userId = resolveUserId(toolContext);
        if (userId == null) {
            return "当前用户未登录，无法查询订单，请先登录后再试";
        }

        Byte s = status == null ? null : status.byteValue();
        long current = page == null || page < 1 ? 1L : page;

        return runAsUser(userId, () -> {
            try {
                Result<List<OrderDetailDto>> result = omsFeignService.pageByStatus(current, s);
                if (result == null || !"200".equals(result.getCode()) || result.getData() == null) {
                    log.warn("查询订单列表失败: userId={}, status={}, message={}",
                            userId, status, result == null ? null : result.getMessage());
                    return "查询订单失败：" + (result == null ? "订单服务无响应" : StrUtil.blankToDefault(result.getMessage(), "未知错误"));
                }

                if (result.getData().isEmpty()) {
                    log.info("AI客服查询订单列表: userId={}, status={}, 无订单", userId, status);
                    return "该用户暂无符合条件的订单";
                }

                List<Map<String, Object>> list = new ArrayList<>();
                for (OrderDetailDto order : result.getData()) {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("订单ID", order.getId());
                    item.put("订单号", order.getOrderSn());
                    item.put("订单状态", mapOrderStatus(order.getStatus()));
                    item.put("实付金额", order.getPayAmount());
                    item.put("下单时间", order.getCreateTime());
                    item.put("商品", order.getOrderItemList() == null ? "" :
                            order.getOrderItemList().stream().map(OrderItemDto::getProductName).toList());
                    list.add(item);
                }

                log.info("AI客服查询订单列表: userId={}, status={}, count={}", userId, status, list.size());
                return JSONUtil.toJsonStr(list);
            } catch (Exception e) {
                log.error("AI客服查询订单列表异常: userId={}, status={}", userId, status, e);
                return "订单服务暂时不可用，请稍后重试";
            }
        });
    }

    /**
     * 查询订单详情
     */
    @Tool(description = "根据订单ID查询订单详情,返回订单号、金额、状态、收货人、物流公司、物流单号、发货时间、签收时间、商品明细等信息。订单ID可通过 queryMyOrders 查询得到；如需物流轨迹请调用 queryOrderLogistics")
    public String queryOrderDetail(@ToolParam(description = "订单ID") Long orderId,
                                   ToolContext toolContext) {
        if (orderId == null) {
            return "订单ID不能为空";
        }
        Long userId = resolveUserId(toolContext);
        if (userId == null) {
            return "当前用户未登录，无法查询订单，请先登录后再试";
        }

        return runAsUser(userId, () -> {
            try {
                Result<OrderDetailDto> result = omsFeignService.getOrderById(orderId);
                if (result == null || !"200".equals(result.getCode()) || result.getData() == null) {
                    log.warn("查询订单详情失败: orderId={}, message={}", orderId, result == null ? null : result.getMessage());
                    return "未查询到该订单：" + (result == null ? "订单服务无响应" : StrUtil.blankToDefault(result.getMessage(), "订单不存在"));
                }

                OrderDetailDto order = result.getData();
                // 双重校验归属，防止越权查询他人订单
                if (order.getMemberId() != null && !order.getMemberId().equals(userId)) {
                    return "无权查看该订单";
                }
                Map<String, Object> summary = new LinkedHashMap<>();
                summary.put("订单号", order.getOrderSn());
                summary.put("订单状态", mapOrderStatus(order.getStatus()));
                summary.put("订单总额", order.getTotalAmount());
                summary.put("实付金额", order.getPayAmount());
                summary.put("收货人", order.getReceiverName());
                summary.put("收货电话", order.getReceiverPhone());
                summary.put("收货地址", StrUtil.nullToEmpty(order.getReceiverProvince())
                        + StrUtil.nullToEmpty(order.getReceiverCity())
                        + StrUtil.nullToEmpty(order.getReceiverRegion())
                        + StrUtil.nullToEmpty(order.getReceiverDetailAddress()));
                summary.put("物流公司", order.getDeliveryCompany());
                summary.put("物流单号", order.getDeliverySn());
                summary.put("发货时间", order.getDeliveryTime());
                summary.put("签收时间", order.getReceiveTime());
                summary.put("支付时间", order.getPayTime());
                summary.put("商品明细", order.getOrderItemList() == null ? List.of() :
                        order.getOrderItemList().stream().map(i -> i.getProductName() + " x" + i.getQuantity()).toList());

                log.info("AI客服查询订单详情: userId={}, orderId={}", userId, orderId);
                return JSONUtil.toJsonStr(summary);
            } catch (Exception e) {
                log.error("AI客服查询订单详情异常: userId={}, orderId={}", userId, orderId, e);
                return "订单服务暂时不可用，请稍后重试";
            }
        });
    }

    /**
     * 查询订单物流信息
     */
    @Tool(description = "根据订单ID查询订单物流信息,返回物流公司、物流单号、发货时间、签收时间和最新物流轨迹。订单ID可通过 queryMyOrders 查询得到")
    public String queryOrderLogistics(@ToolParam(description = "订单ID") Long orderId,
                                      ToolContext toolContext) {
        if (orderId == null) {
            return "订单ID不能为空";
        }
        Long userId = resolveUserId(toolContext);
        if (userId == null) {
            return "当前用户未登录，无法查询订单物流，请先登录后再试";
        }

        return runAsUser(userId, () -> {
            try {
                Result<LogisticsDto> result = omsFeignService.getOrderLogistics(orderId);
                if (result == null || !"200".equals(result.getCode()) || result.getData() == null) {
                    log.warn("查询订单物流失败: orderId={}, message={}", orderId, result == null ? null : result.getMessage());
                    return "未查询到该订单的物流信息：" + (result == null ? "订单服务无响应" : StrUtil.blankToDefault(result.getMessage(), "订单不存在或无权查看"));
                }

                LogisticsDto logistics = result.getData();
                Map<String, Object> summary = new LinkedHashMap<>();
                summary.put("订单号", logistics.getOrderSn());
                summary.put("物流公司", StrUtil.blankToDefault(logistics.getDeliveryCompany(), "暂无"));
                summary.put("物流单号", StrUtil.blankToDefault(logistics.getDeliverySn(), "暂无"));
                summary.put("发货时间", logistics.getDeliveryTime());
                summary.put("签收时间", logistics.getReceiveTime());
                List<Map<String, Object>> traces = new ArrayList<>();
                if (logistics.getTraces() != null) {
                    for (LogisticsDto.Trace trace : logistics.getTraces()) {
                        Map<String, Object> item = new LinkedHashMap<>();
                        item.put("时间", trace.getTime());
                        item.put("状态", trace.getContent());
                        traces.add(item);
                    }
                }
                summary.put("物流轨迹", traces);
                if (StrUtil.isBlank(logistics.getDeliveryCompany())
                        && StrUtil.isBlank(logistics.getDeliverySn())
                        && traces.isEmpty()) {
                    summary.put("提示", "该订单暂未发货，暂无物流信息");
                }

                log.info("AI客服查询订单物流: userId={}, orderId={}, traces={}", userId, orderId, traces.size());
                return JSONUtil.toJsonStr(summary);
            } catch (Exception e) {
                log.error("AI客服查询订单物流异常: userId={}, orderId={}", userId, orderId, e);
                return "订单服务暂时不可用，请稍后重试";
            }
        });
    }

    private Long resolveUserId(ToolContext toolContext) {
        if (toolContext == null || toolContext.getContext() == null) {
            return null;
        }
        Object value = toolContext.getContext().get("userId");
        if (value == null) {
            return null;
        }
        try {
            long id = value instanceof Number n ? n.longValue() : Long.parseLong(value.toString());
            return id > 0 ? id : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * 以指定用户身份执行 Feign 调用，使 FeignRequestInterceptor 能透传 userId 给下游服务
     */
    private String runAsUser(Long userId, java.util.function.Supplier<String> action) {
        Long previousUserId = UserHolder.getUserId();
        String previousUserType = UserHolder.getUserType();
        UserHolder.setUserId(userId);
        try {
            return action.get();
        } finally {
            if (previousUserId == null) {
                UserHolder.remove();
            } else {
                UserHolder.setUserId(previousUserId);
                if (previousUserType != null) {
                    UserHolder.setUserType(previousUserType);
                }
            }
        }
    }

    private String mapOrderStatus(Byte status) {
        if (status == null) {
            return "未知";
        }
        return switch (status) {
            case 0 -> "待付款";
            case 1 -> "待发货";
            case 2 -> "已发货(待收货)";
            case 3 -> "已完成";
            case 4 -> "已关闭";
            case 5 -> "无效订单";
            default -> "未知";
        };
    }
}
