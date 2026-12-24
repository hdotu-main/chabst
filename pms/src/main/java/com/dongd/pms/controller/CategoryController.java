package com.dongd.pms.controller;


import com.dongd.common.pojo.annotation.PublicAccess;
import com.dongd.common.pojo.dto.pms.CategoryBasicDto;
import com.dongd.common.pojo.dto.pms.CategoryDto;
import com.dongd.common.util.PageResult;
import com.dongd.common.util.Result;
import com.dongd.common.valid.Insert;
import com.dongd.common.valid.Update;
import com.dongd.pms.pojo.entity.Category;
import com.dongd.pms.pojo.qo.CategoryQo;
import com.dongd.pms.pojo.vo.CategoryVo;
import com.dongd.pms.service.ICategoryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.NotEmpty;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * <p>
 * 商品分类 前端控制器
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
@Tag(name = "商品分类")
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/category")
public class CategoryController {

    private final ICategoryService categoryService;

    @PublicAccess
    @GetMapping("/list-tree")
    @Operation(summary = "获取所有三级分类树")
    public Result<List<CategoryVo>> listTree() {
        return Result.success(categoryService.listTree());
    }

    @PublicAccess
    @GetMapping("/list-level-one")
    @Operation(summary = "获取所有第一级分类")
    public Result<List<CategoryVo>> listLevelOne() {
        return Result.success(categoryService.listLevelOne());
    }

    @PublicAccess
    @GetMapping("/list-level-two-by-one-id")
    @Operation(summary = "根据一级Id获取所有第二级分类")
    public Result<List<CategoryVo>> listLevelTwo(Long oneId) {
        return Result.success(categoryService.listLevelTwo(oneId));
    }

    @PublicAccess
    @GetMapping("/list-level-three-by-two-id")
    @Operation(summary = "根据第二级Id获取所有第三级分类")
    public Result<List<CategoryVo>> listLevelThree(Long twoId) {
        return Result.success(categoryService.listLevelThree(twoId));
    }

    @PublicAccess
    @GetMapping("/get-one-tree-by-level-one-id")
    @Operation(summary = "根据一级Id获取一棵分类树")
    public Result<CategoryVo> getOneTreeByLevelOneId(Long oneId) {
        return Result.success(categoryService.getOneTreeByLevelOneId(oneId));
    }

    @PublicAccess
    @GetMapping("/list-by-subject-id/{subjectId}")
    @Operation(summary = "根据主题Id获取分类")
    public Result<List<CategoryBasicDto>> listBySubjectId(@PathVariable Long subjectId) {
        return Result.success(categoryService.listBySubjectId(subjectId));
    }

    @PublicAccess
    @GetMapping("/list-by-brand-id/{brandId}")
    @Operation(summary = "根据品牌Id获取分类列表")
    public Result<List<CategoryVo>> listByBrandId(@PathVariable Long brandId) {
        return Result.success(categoryService.listByBrandId(brandId));
    }

    @PublicAccess
    @GetMapping("/get-by-id/{id}")
    @Operation(summary = "根据Id获取分类")
    public Result<Category> getById(@PathVariable Long id) {
        return Result.success(categoryService.getById(id));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/page")
    @Operation(summary = "分页获取分类")
    public Result<PageResult<Category>> page(@Validated CategoryQo categoryQo) {
        return Result.success(categoryService.pageItem(categoryQo));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/remove-batch-by-ids")
    @Operation(summary = "根据ids批量删除分类")
    public Result<Void> deleteBatch(@RequestBody @NotEmpty(message = "Ids列表不能为空") List<Long> ids) {
        return categoryService.deleteBatch(ids);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/update-by-id")
    @Operation(summary = "根据id更新分类")
    public Result<Void> updateById(@RequestBody @Validated(Update.class) CategoryDto categoryDto) {
        return categoryService.modifyById(categoryDto);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/save")
    @Operation(summary = "保存分类")
    public Result<Void> save(@RequestBody @Validated(Insert.class) CategoryDto categoryDto) {
        return categoryService.add(categoryDto);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/update-batch-navigation")
    @Operation(summary = "批量更新导航状态")
    public Result<Void> updateBatchNavigation(@RequestBody @NotEmpty(message = "Ids列表不能为空") List<Long> ids) {
        return categoryService.updateBatchNavigation(ids);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/update-batch-status")
    @Operation(summary = "批量更新显示状态")
    public Result<Void> updateBatchStatus(@RequestBody @NotEmpty(message = "Ids列表不能为空") List<Long> ids) {
        return categoryService.updateBatchStatus(ids);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/upload-icon")
    @Operation(summary = "上传图标")
    public Result<String> uploadIcon(MultipartFile file) {
        return Result.success(categoryService.uploadIcon(file));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/remove-icon")
    @Operation(summary = "删除图标")
    public Result<Void> removeIcon(@NotEmpty(message = "图标地址不能为空") String icon) {
        return categoryService.removeIcon(icon);
    }

    @PublicAccess
    @GetMapping("/list-basic-by-ids")
    @Operation(summary = "根据ids获取分类基础信息")
    public Result<List<CategoryBasicDto>> listBasicByIds(@RequestParam @NotEmpty(message = "Ids不能为空") List<Long> ids) {
        return Result.success(categoryService.listBasicByIds(ids));
    }
}
