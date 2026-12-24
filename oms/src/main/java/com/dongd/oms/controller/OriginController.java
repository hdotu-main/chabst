package com.dongd.oms.controller;


import com.dongd.common.util.Result;
import com.dongd.oms.pojo.entity.Origin;
import com.dongd.oms.service.IOriginService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * <p>
 * 发货地址 前端控制器
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
@Tag(name = "发货地址")
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/origin")
public class OriginController {

    private final IOriginService originService;

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/addOrModify")
    @Operation(summary = "添加或修改发货地址")
    public Result<Void> addOrModify(@Validated Origin origin) {
        return originService.saveOrUpdate(origin) ? Result.success() : Result.error();
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/list")
    @Operation(summary = "获取发货地址列表")
    public Result<List<Origin>> list() {
        return Result.success(originService.list());
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("remove-by-id")
    @Operation(summary = "删除发货地址")
    public Result<Void> removeById(@RequestParam Long id) {
        return originService.removeById(id) ? Result.success() : Result.error();
    }
}
