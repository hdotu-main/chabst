package com.dongd.oms.controller;


import com.dongd.common.pojo.annotation.PublicAccess;
import com.dongd.common.pojo.dto.oms.FreightDto;
import com.dongd.common.util.PageResult;
import com.dongd.common.util.Result;
import com.dongd.oms.service.IFreightService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * <p>
 * 运费模版 前端控制器
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
@Tag(name = "运费模版")
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/freight")
public class FreightController {

    private final IFreightService freightService;

    @PublicAccess
    @GetMapping("/list-by-ids")
    @Operation(summary = "根据ids列表查询")
    public Result<List<FreightDto>> listByIds(@RequestParam List<Long> ids) {
        return Result.success(freightService.listDtoByIds(ids));
    }

    @PublicAccess
    @GetMapping("/get-by-id/{id}")
    @Operation(summary = "根据id查询运费模板详情")
    public Result<FreightDto> getById(@PathVariable Long id) {
        return Result.success(freightService.getDetailById(id));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/page")
    @Operation(summary = "分页查询运费模板")
    public Result<PageResult<FreightDto>> page(@RequestParam(defaultValue = "1") Long current,
                                               @RequestParam(defaultValue = "10") Long size,
                                               @RequestParam(required = false) String keyword) {
        return Result.success(freightService.pageFreight(
                current == null ? 1 : current,
                size == null ? 10 : size,
                keyword));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/save")
    @Operation(summary = "新增运费模板")
    public Result<Void> save(@RequestBody FreightDto freightDto) {
        return freightService.saveFreight(freightDto);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/update")
    @Operation(summary = "修改运费模板")
    public Result<Void> update(@RequestBody FreightDto freightDto) {
        return freightService.updateFreight(freightDto);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/remove/{id}")
    @Operation(summary = "删除运费模板")
    public Result<Void> remove(@PathVariable Long id) {
        return freightService.removeFreight(id);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/update-status/{id}")
    @Operation(summary = "启用/停用运费模板")
    public Result<Void> updateStatus(@PathVariable Long id, @RequestParam Byte status) {
        return freightService.updateStatus(id, status);
    }
}
