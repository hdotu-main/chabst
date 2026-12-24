package com.dongd.sms.controller;


import cn.hutool.core.bean.BeanUtil;
import com.dongd.common.pojo.annotation.PublicAccess;
import com.dongd.common.pojo.dto.sms.LadderDto;
import com.dongd.common.util.Result;
import com.dongd.sms.pojo.entity.Ladder;
import com.dongd.sms.service.ILadderService;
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
 * 商品阶梯价格 前端控制器
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
@Tag(name = "商品阶梯价格")
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/ladder")
public class LadderController {

    private final ILadderService ladderService;

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/save-batch")
    @Operation(summary = "批量保存商品阶梯价格")
    public Result<Void> saveBatch(@RequestBody @Validated @NotEmpty(message = "商品阶梯价格不能为空") List<LadderDto> ladderDTOList) {
        return ladderService.saveBatchItem(ladderDTOList);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/remove-batch-by-product-ids")
    @Operation(summary = "根据商品ids批量删除商品阶梯价格")
    public Result<Void> removeBatchByProductIds(@RequestBody @NotEmpty(message = "商品id不能为空") List<Long> productIds) {
        return ladderService.removeBatchByProductIds(productIds);
    }

    @PublicAccess
    @GetMapping("/list-by-product-id")
    @Operation(summary = "根据商品id查询商品阶梯价格")
    public Result<List<LadderDto>> listByProductId(Long productId) {
        List<Ladder> ladders = ladderService.lambdaQuery()
                .eq(Ladder::getProductId, productId)
                .orderByAsc(Ladder::getProductCount)
                .list();
        return Result.success(BeanUtil.copyToList(ladders, LadderDto.class));
    }
}
