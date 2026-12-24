package com.dongd.crm.controller;


import com.dongd.common.pojo.annotation.PublicAccess;
import com.dongd.common.pojo.dto.crm.StrategyCommentDto;
import com.dongd.common.util.Result;
import com.dongd.crm.pojo.qo.StrategyCommentQo;
import com.dongd.crm.pojo.vo.StrategyCommentVo;
import com.dongd.crm.service.IStrategyCommentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * <p>
 * 攻略评论表 前端控制器
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
@Tag(name = "攻略评论表")
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/strategy-comment")
public class StrategyCommentController {

    private final IStrategyCommentService strategyCommentService;

    @PreAuthorize("hasRole('USER')")
    @PostMapping
    @Operation(summary = "添加攻略评论")
    public Result<Void> add(@RequestBody @NotNull(message = "评论DTO不能为空") @Validated StrategyCommentDto strategyCommentDto) {
        return strategyCommentService.add(strategyCommentDto);
    }

    @PreAuthorize("hasRole('USER')")
    @DeleteMapping("/{id}")
    @Operation(summary = "根据id删除攻略评论")
    public Result<Void> delete(@PathVariable @Parameter(description = "评论id") Long id) {
        strategyCommentService.delete(id);
        return Result.success();
    }

    @PublicAccess
    @GetMapping("/rollPage")
    @Operation(summary = "滚动分页查询攻略评论")
    public Result<List<StrategyCommentVo>> rollPage(@Validated StrategyCommentQo strategyCommentQo) {
        return Result.success(strategyCommentService.rollPageComments(strategyCommentQo));
    }
}
