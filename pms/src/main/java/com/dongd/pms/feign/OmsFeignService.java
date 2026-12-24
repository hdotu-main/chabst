package com.dongd.pms.feign;

import com.dongd.common.pojo.dto.oms.OrderDetailDto;
import com.dongd.common.util.Result;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.List;

@FeignClient("oms")
public interface OmsFeignService {

    @GetMapping("/oms/order/get-member-ids-by-product-id/{id}")
    @Operation(summary = "获取已买会员id")
    Result<List<Long>> getMemberIds(@PathVariable Long id);

    @GetMapping("/oms/order/get-by-id/{id}")
    @Operation(summary = "根据id查询订单")
    Result<OrderDetailDto> getById(@PathVariable Long id);
}
