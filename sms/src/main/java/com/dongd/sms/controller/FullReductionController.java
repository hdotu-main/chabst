package com.dongd.sms.controller;


import cn.hutool.core.bean.BeanUtil;
import com.dongd.common.pojo.annotation.PublicAccess;
import com.dongd.common.pojo.dto.sms.FullReductionDto;
import com.dongd.common.util.Result;
import com.dongd.sms.pojo.entity.FullReduction;
import com.dongd.sms.service.IFullReductionService;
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
 * 商品满减 前端控制器
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
@Tag(name = "商品满减")
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/full-reduction")
public class FullReductionController {

    private final IFullReductionService fullReductionService;

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/save-batch")
    @Operation(summary = "批量保存商品满减")
    public Result<Void> saveBatch(@RequestBody @Validated @NotEmpty(message = "不能为空") List<FullReductionDto> fullReductionDTOS) {
        return fullReductionService.saveBatchItem(fullReductionDTOS);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/remove-batch-by-product-ids")
    @Operation(summary = "根据商品ids批量删除商品满减")
    public Result<Void> removeBatchByProductId(@RequestBody @NotEmpty(message = "商品id不能为空") List<Long> productIds) {
        return fullReductionService.removeBatchByProductId(productIds);
    }

    @PublicAccess
    @GetMapping("/list-by-product-id")
    @Operation(summary = "根据商品id查询商品满减")
    public Result<List<FullReductionDto>> listByProductId(Long productId) {
        return Result.success(BeanUtil.copyToList(fullReductionService.lambdaQuery().eq(FullReduction::getProductId, productId).orderByAsc(FullReduction::getFullPrice).list(), FullReductionDto.class));
    }
}
