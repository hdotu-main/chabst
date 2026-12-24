package com.dongd.pms.feign;

import com.dongd.common.pojo.dto.pms.SkuStockDto;
import com.dongd.common.util.Result;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.constraints.NotEmpty;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@FeignClient("pms")
public interface PmsFeignService {

    @PostMapping("/pms/sku-stock/save-batch")
    @Operation(summary = "批量保存商品sku库存")
    Result<Void> saveBatch(@RequestBody @Validated @NotEmpty(message = "商品sku库存不能为空") List<SkuStockDto> skuStockDTOList);

    @DeleteMapping("/pms/sku-stock/remove-batch-by-product-ids")
    @Operation(summary = "根据商品ids批量删除商品sku库存")
    Result<Void> removeBatchByProductIds(@RequestBody @NotEmpty(message = "商品id不能为空") List<Long> productIds);

    @GetMapping("/pms/sku-stock/list-by-product-id")
    @Operation(summary = "根据商品id查询商品sku库存")
    Result<List<SkuStockDto>> listByProductId(@RequestParam Long productId);
}
