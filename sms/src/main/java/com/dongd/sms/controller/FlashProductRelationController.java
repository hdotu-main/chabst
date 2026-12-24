package com.dongd.sms.controller;


import com.dongd.common.pojo.annotation.PublicAccess;
import com.dongd.common.pojo.dto.sms.FlashProductRelationDto;
import com.dongd.common.util.PageResult;
import com.dongd.common.util.Result;
import com.dongd.common.valid.Insert;
import com.dongd.common.valid.Update;
import com.dongd.sms.pojo.entity.FlashProductRelation;
import com.dongd.sms.pojo.qo.FlashProductRelationQo;
import com.dongd.sms.service.IFlashProductRelationService;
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
 * 秒杀商品关联 前端控制器
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
@Tag(name = "秒杀商品关联")
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/flash-product-relation")
public class FlashProductRelationController {

    private final IFlashProductRelationService flashProductRelationService;

    @PublicAccess
    @GetMapping("/get-by-id/{id}")
    @Operation(summary = "通过ID查询秒杀商品关联")
    public Result<FlashProductRelation> getById(@PathVariable Long id) {
        return Result.success(flashProductRelationService.getById(id));
    }

    @PublicAccess
    @GetMapping("/page")
    @Operation(summary = "分页查询秒杀商品关联")
    public Result<PageResult<FlashProductRelation>> page(@Validated FlashProductRelationQo flashProductRelationQo) {
        return Result.success(flashProductRelationService.pageItem(flashProductRelationQo));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/remove-batch-by-ids")
    @Operation(summary = "批量删除秒杀商品关联")
    public Result<Void> removeBatchByIds(@RequestBody @NotEmpty(message = "ids不能为空") List<Long> ids) {
        return flashProductRelationService.removeBatchItem(ids);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/save-batch")
    @Operation(summary = "批量保存秒杀商品关联")
    public Result<Void> saveBatch(@RequestBody @Validated(Insert.class) @NotEmpty(message = "集合不能为空") List<FlashProductRelationDto> flashProductRelationDTOList) {
        return flashProductRelationService.saveBatchItem(flashProductRelationDTOList);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/update-by-id")
    @Operation(summary = "通过ID更新秒杀商品关联")
    public Result<Void> updateById(@RequestBody @Validated(Update.class) FlashProductRelationDto flashProductRelationDto) {
        return flashProductRelationService.updateBatchItem(flashProductRelationDto);
    }

    @PublicAccess
    @GetMapping("/page-product-ids-by-promotion-and-session")
    @Operation(summary = "通过促销和会话查询商品ID分页")
    public Result<List<Long>> pageProductIdsByPromotionAndSession(Long current, Long flashId, Long flashSessionId) {
        return Result.success(flashProductRelationService.pageProductIdsByPromotionAndSession(current, flashId, flashSessionId));
    }

    @PublicAccess
    @GetMapping("/judge-flash-status")
    @Operation(summary = "判断秒杀商品是否在秒杀时间段内")
    public Result<Boolean> judgeFlashStatus(@RequestParam("productId") Long productId, @RequestParam Long flashPromotionId, @RequestParam Long flashPromotionSessionId) {
        return Result.success(flashProductRelationService.judgeFlashStatus(productId, flashPromotionId, flashPromotionSessionId));
    }
}
