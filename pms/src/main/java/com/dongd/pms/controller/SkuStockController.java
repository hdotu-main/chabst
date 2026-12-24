package com.dongd.pms.controller;


import cn.hutool.core.bean.BeanUtil;
import com.dongd.common.pojo.annotation.PublicAccess;
import com.dongd.common.pojo.dto.pms.SkuProductDto;
import com.dongd.common.pojo.dto.pms.SkuStockDto;
import com.dongd.common.util.Result;
import com.dongd.pms.pojo.entity.SkuStock;
import com.dongd.pms.service.ISkuStockService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.NotEmpty;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * <p>
 * 商品sku库存 前端控制器
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
@Tag(name = "商品sku库存")
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/sku-stock")
public class SkuStockController {

    private final ISkuStockService skuStockService;

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/save-batch")
    @Operation(summary = "批量保存商品sku库存")
    public Result<Void> saveBatch(@RequestBody @Validated @NotEmpty(message = "skuStockDTOList不能为空") List<SkuStockDto> skuStockDTOList) {
        skuStockService.saveBatch(BeanUtil.copyToList(skuStockDTOList, SkuStock.class));
        return Result.success();
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/remove-batch-by-product-ids")
    @Operation(summary = "根据商品ids批量删除商品sku库存")
    public Result<Void> removeBatchByProductIds(@RequestBody @NotEmpty(message = "商品id不能为空") List<Long> productIds) {
        skuStockService.lambdaUpdate()
                .in(SkuStock::getProductId, productIds)
                .remove();
        return Result.success();
    }

    @PublicAccess
    @GetMapping("/list-by-product-id")
    @Operation(summary = "根据商品id查询商品sku库存")
    public Result<List<SkuStockDto>> listByProductId(Long productId) {
        return Result.success(BeanUtil.copyToList(skuStockService.listByProductId(productId), SkuStockDto.class));
    }

    @PublicAccess
    @GetMapping("/judge-stock")
    @Operation(summary = "判断商品库存")
    public Result<Boolean> judgeStock(@RequestParam List<Long> skuIds, @RequestParam List<Integer> quantities) {
        return Result.success(skuStockService.judgeStock(skuIds, quantities));
    }

    @PublicAccess
    @GetMapping("/get-by-id")
    @Operation(summary = "根据id查询商品sku库存")
    public Result<SkuStock> getById(Long id) {
        return Result.success(skuStockService.getById(id));
    }

    @PublicAccess
    @GetMapping("/get-product-by-sku-id")
    @Operation(summary = "根据sku id查询sku与商品基础信息")
    public Result<SkuProductDto> getProductBySkuId(Long skuId) {
        return Result.success(skuStockService.getSkuProductBySkuId(skuId));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/update-batch")
    @Operation(summary = "批量更新商品sku库存")
    public Result<Void> update(@RequestBody List<SkuStock> skuStocks) {
        skuStockService.updateBatchById(skuStocks);
        return Result.success();
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/update-stock")
    @Operation(summary = "批量修改库存")
    public Result<Void> updateStock(@RequestBody List<Long> skuIds,
                                    @RequestParam List<Integer> quantities,
                                    @RequestParam Integer action) {
        skuStockService.updateStock(skuIds, quantities, action);
        return Result.success();
    }
}
