package com.dongd.pms.controller;


import com.dongd.common.pojo.annotation.PublicAccess;
import com.dongd.common.pojo.dto.pms.AttributeGroupDto;
import com.dongd.common.pojo.qo.BaseQo;
import com.dongd.common.util.PageResult;
import com.dongd.common.util.Result;
import com.dongd.common.valid.Insert;
import com.dongd.common.valid.Update;
import com.dongd.pms.pojo.entity.AttributeGroup;
import com.dongd.pms.pojo.vo.AttributeGroupVo;
import com.dongd.pms.service.IAttributeGroupService;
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
 * 属性分组 前端控制器
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
@Tag(name = "属性分组")
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/attribute-group")
public class AttributeGroupController {

    private final IAttributeGroupService attributeGroupService;

    @PublicAccess
    @GetMapping("/list-with-attribute")
    @Operation(summary = "获取属性分组列表及其旗下属性")
    public Result<List<AttributeGroupVo>> listWithAttribute() {
        return Result.success(attributeGroupService.listWithAttribute());
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/get-by-id/{id}")
    @Operation(summary = "根据id获取属性分组")
    public Result<AttributeGroup> getById(@PathVariable Long id) {
        return Result.success(attributeGroupService.getById(id));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/page")
    @Operation(summary = "分页获取属性分组")
    public Result<PageResult<AttributeGroup>> page(@Validated BaseQo baseQo) {
        return Result.success(attributeGroupService.pageItem(baseQo));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/delete-batch-by-ids")
    @Operation(summary = "批量删除属性分组")
    public Result<Void> deleteBatchByIds(@RequestBody @NotEmpty(message = "ids不能为空") List<Long> ids) {
        return attributeGroupService.deleteBatchByIds(ids);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/save")
    @Operation(summary = "新增属性分组")
    public Result<Void> save(@RequestBody @Validated(Insert.class) AttributeGroupDto attributeGroupDto) {
        return attributeGroupService.add(attributeGroupDto);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/update")
    @Operation(summary = "更新属性分组")
    public Result<Void> update(@RequestBody @Validated(Update.class) AttributeGroupDto attributeGroupDto) {
        return attributeGroupService.modifyById(attributeGroupDto);
    }
}
