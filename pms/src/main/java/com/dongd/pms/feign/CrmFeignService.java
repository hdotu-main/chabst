package com.dongd.pms.feign;

import com.dongd.common.pojo.dto.crm.MemberDto;
import com.dongd.common.util.Result;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.List;

@FeignClient("crm")
public interface CrmFeignService {

    @GetMapping("/crm/member/get-by-id/{id}")
    @Operation(summary = "根据id获取会员")
    Result<MemberDto> getById(@PathVariable Long id);

    @GetMapping("/crm/strategy/get-hots-by-product-id/{productId}")
    @Operation(summary = "根据商品ID获取热门攻略封面列表")
    Result<List<String>> getHotStrategyCoversByProductId(@PathVariable Long productId);

    @GetMapping("/crm/favorite-product/list-favorite-product-ids")
    @Operation(summary = "获取收藏商品id列表")
    Result<List<Long>> listFavoriteProductIds();
}
