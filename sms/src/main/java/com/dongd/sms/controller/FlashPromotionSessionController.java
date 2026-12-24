package com.dongd.sms.controller;


import cn.hutool.core.bean.BeanUtil;
import com.dongd.common.pojo.annotation.PublicAccess;
import com.dongd.common.pojo.dto.sms.FlashPromotionSessionDto;
import com.dongd.common.util.Result;
import com.dongd.common.valid.Insert;
import com.dongd.common.valid.Update;
import com.dongd.sms.pojo.entity.FlashPromotionSession;
import com.dongd.sms.pojo.vo.FlashPromotionSessionVo;
import com.dongd.sms.service.IFlashPromotionSessionService;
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
 * 秒杀活动场次表 前端控制器
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
@Tag(name = "秒杀活动场次表")
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/flash-promotion-session")
public class FlashPromotionSessionController {

    private final IFlashPromotionSessionService flashPromotionSessionService;

    @PublicAccess
    @GetMapping("/list")
    @Operation(summary = "获取全部秒杀活动场次")
    public Result<List<FlashPromotionSession>> list() {
        return Result.success(flashPromotionSessionService.lambdaQuery().orderByAsc(FlashPromotionSession::getId).list());
    }

    @PublicAccess
    @GetMapping("/list-detail-by-promotion-id")
    @Operation(summary = "根据promotionID获取秒杀活动场次详情")
    public Result<List<FlashPromotionSessionVo>> listDetailByPromotionId(Long promotionId) {
        return Result.success(flashPromotionSessionService.listDetailByPromotionId(promotionId));
    }

    @PublicAccess
    @GetMapping("/get-by-id/{id}")
    @Operation(summary = "根据id获取秒杀活动场次")
    public Result<FlashPromotionSession> getById(@PathVariable Long id) {
        return Result.success(flashPromotionSessionService.getById(id));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/remove-by-id")
    @Operation(summary = "根据id删除秒杀活动场次")
    public Result<Void> removeById(@RequestParam Long id) {
        return flashPromotionSessionService.deleteById(id);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/save")
    @Operation(summary = "保存秒杀活动场次")
    public Result<Void> save(@RequestBody @Validated(Insert.class) FlashPromotionSessionDto flashPromotionSessionDto) {
        flashPromotionSessionService.save(BeanUtil.copyProperties(flashPromotionSessionDto, FlashPromotionSession.class));
        return Result.success();
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/update-by-id")
    @Operation(summary = "根据id更新秒杀活动场次")
    public Result<Void> updateById(@RequestBody @Validated(Update.class) FlashPromotionSessionDto flashPromotionSessionDto) {
        flashPromotionSessionService.updateById(BeanUtil.copyProperties(flashPromotionSessionDto, FlashPromotionSession.class));
        return Result.success();
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/update-batch-status-by-ids")
    @Operation(summary = "批量更新秒杀活动场次状态")
    public Result<Void> updateBatchStatusByIds(@RequestBody @NotEmpty(message = "ids不能为空") List<Long> ids) {
        flashPromotionSessionService.lambdaUpdate()
                .in(FlashPromotionSession::getId, ids)
                .setSql("status = CASE WHEN status = 0 THEN 1 ELSE 0 END")
                .update();
        return Result.success();
    }
}
