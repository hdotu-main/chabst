package com.dongd.sms.controller;


import cn.hutool.core.bean.BeanUtil;
import com.dongd.common.pojo.annotation.PublicAccess;
import com.dongd.common.pojo.dto.sms.FlashPromotionDto;
import com.dongd.common.util.PageResult;
import com.dongd.common.util.Result;
import com.dongd.common.valid.Insert;
import com.dongd.common.valid.Update;
import com.dongd.sms.pojo.entity.FlashPromotion;
import com.dongd.sms.pojo.qo.FlashPromotionQo;
import com.dongd.sms.service.IFlashPromotionService;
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
 * 秒杀活动表 前端控制器
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
@Tag(name = "秒杀活动表")
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/flash-promotion")
public class FlashPromotionController {

    private final IFlashPromotionService flashPromotionService;

    @PublicAccess
    @GetMapping("/get-by-id/{id}")
    @Operation(summary = "通过ID查询秒杀活动")
    public Result<FlashPromotion> getById(@PathVariable Long id) {
        return Result.success(flashPromotionService.getById(id));
    }

    @PublicAccess
    @GetMapping("/page")
    @Operation(summary = "分页查询秒杀活动")
    public Result<PageResult<FlashPromotion>> page(@Validated FlashPromotionQo flashPromotionQo) {
        return Result.success(flashPromotionService.pageItem(flashPromotionQo));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/remove-batch-by-ids")
    @Operation(summary = "批量删除秒杀活动")
    public Result<Void> removeBatchByIds(@RequestBody @NotEmpty(message = "id不能为空") List<Long> ids) {
        return flashPromotionService.deleteBatchByIds(ids);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/save")
    @Operation(summary = "保存秒杀活动")
    public Result<Void> save(@RequestBody @Validated(Insert.class) FlashPromotionDto flashPromotionDto) {
        flashPromotionService.save(BeanUtil.copyProperties(flashPromotionDto, FlashPromotion.class));
        return Result.success();
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/update-by-id")
    @Operation(summary = "通过ID更新秒杀活动")
    public Result<Void> updateById(@RequestBody @Validated(Update.class) FlashPromotionDto flashPromotionDto) {
        flashPromotionService.updateById(BeanUtil.copyProperties(flashPromotionDto, FlashPromotion.class));
        return Result.success();
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/update-batch-status-by-ids")
    @Operation(summary = "批量更新秒杀活动状态")
    public Result<Void> updateBatchStatusByIds(@RequestBody @NotEmpty(message = "ids不能为空") List<Long> ids) {
        flashPromotionService.lambdaUpdate()
                .in(FlashPromotion::getId, ids)
                .setSql("status = CASE WHEN status = 0 THEN 1 ELSE 0 END")
                .update();
        return Result.success();
    }

    @PublicAccess
    @GetMapping("/get-current-flash")
    @Operation(summary = "获取当前秒杀活动")
    public Result<FlashPromotion> getCurrentFlash() {
        return Result.success(flashPromotionService.getCurrentFlash());
    }
}
