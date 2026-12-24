package com.dongd.crm.controller;


import com.dongd.common.pojo.annotation.PublicAccess;
import com.dongd.common.pojo.dto.crm.StrategyReplyDto;
import com.dongd.common.util.PageResult;
import com.dongd.common.util.Result;
import com.dongd.crm.pojo.vo.StrategyReplyVo;
import com.dongd.crm.service.IStrategyReplyService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

/**
 * <p>
 * 攻略回复表 前端控制器
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
@Tag(name = "攻略回复表")
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/strategy-reply")
public class StrategyReplyController {

    private final IStrategyReplyService strategyReplyService;

    @PreAuthorize("hasRole('USER')")
    @PostMapping("/add")
    @Operation(summary = "添加回复")
    public Result<Void> add(@RequestBody @NotNull(message = "策略回复DTO不能为空") @Validated StrategyReplyDto strategyReplyDto) {
        return strategyReplyService.add(strategyReplyDto);
    }

    @PreAuthorize("hasRole('USER')")
    @DeleteMapping("/{id}")
    @Operation(summary = "根据id删除回复")
    public Result<Void> delete(@PathVariable Long id) {
        return strategyReplyService.delete(id);
    }

    @PublicAccess
    @GetMapping("/page")
    @Operation(summary = "分页查询回复")
    public Result<PageResult<StrategyReplyVo>> page(Long commentId, @Parameter(description = "页码") Long current) {
        return Result.success(strategyReplyService.pageReply(commentId, current));
    }
}
