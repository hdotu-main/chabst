package com.dongd.pms.controller;


import com.dongd.common.pojo.annotation.PublicAccess;
import com.dongd.common.pojo.dto.pms.AttributeDto;
import com.dongd.common.util.PageResult;
import com.dongd.common.util.Result;
import com.dongd.common.valid.Insert;
import com.dongd.common.valid.Update;
import com.dongd.pms.pojo.entity.Attribute;
import com.dongd.pms.pojo.qo.AttributeQo;
import com.dongd.pms.pojo.vo.AttributeVo;
import com.dongd.pms.service.IAttributeService;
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
 * 商品属性 前端控制器
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
@Tag(name = "商品属性")
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/attribute")
public class AttributeController {

    private final IAttributeService attributeService;

    @PublicAccess
    @GetMapping("/list-by-category-id")
    @Operation(summary = "根据分类id获取属性")
    public Result<List<AttributeVo>> listByCategoryId(Long categoryId) {
        return Result.success(attributeService.listByCategoryId(categoryId));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/get-by-id/{id}")
    @Operation(summary = "根据Id获取属性")
    public Result<Attribute> getById(@PathVariable Long id) {
        return Result.success(attributeService.getById(id));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/page")
    @Operation(summary = "分页查询属性")
    public Result<PageResult<Attribute>> page(@Validated AttributeQo attributeQo) {
        return Result.success(attributeService.pageItem(attributeQo));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/remove-batch-by-ids")
    @Operation(summary = "根据ids批量删除属性")
    public Result<Void> removeBatchByIds(@RequestBody @NotEmpty(message = "ids不能为空") List<Long> ids) {
        return attributeService.deleteBatchByIds(ids);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/save")
    @Operation(summary = "保存属性")
    public Result<Void> save(@RequestBody @Validated(Insert.class) AttributeDto attributeDto) {
        return attributeService.add(attributeDto);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/update-by-id")
    @Operation(summary = "根据Id更新属性")
    public Result<Void> updateById(@RequestBody @Validated(Update.class) AttributeDto attributeDto) {
        return attributeService.mofidyById(attributeDto);
    }
}
