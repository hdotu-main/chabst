package com.dongd.ai.feign;

import com.dongd.common.pojo.dto.oms.LogisticsDto;
import com.dongd.common.pojo.dto.oms.OrderDetailDto;
import com.dongd.common.util.Result;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

/**
 * <p>
 * 订单服务 Feign 客户端(供 AI 客服查询订单)
 * </p>
 *
 * @author Ascence
 */
@FeignClient("oms")
public interface OmsFeignService {

    @GetMapping("/oms/order/get-by-id/{id}")
    @Operation(summary = "根据id查询订单详情")
    Result<OrderDetailDto> getOrderById(@PathVariable Long id);

    @GetMapping("/oms/order/page-by-status")
    @Operation(summary = "查询当前用户订单列表(按状态筛选)")
    Result<List<OrderDetailDto>> pageByStatus(@RequestParam Long current,
                                              @RequestParam(required = false) Byte status);

    @GetMapping("/oms/order/logistics/{id}")
    @Operation(summary = "查询订单物流信息")
    Result<LogisticsDto> getOrderLogistics(@PathVariable Long id);
}
