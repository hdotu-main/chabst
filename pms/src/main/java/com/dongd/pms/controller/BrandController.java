package com.dongd.pms.controller;


import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.dongd.common.pojo.annotation.PublicAccess;
import com.dongd.common.pojo.dto.pms.BrandDto;
import com.dongd.common.util.PageResult;
import com.dongd.common.util.Result;
import com.dongd.common.valid.Insert;
import com.dongd.common.valid.Update;
import com.dongd.pms.pojo.entity.Brand;
import com.dongd.pms.pojo.qo.BrandQo;
import com.dongd.pms.pojo.vo.BrandDetailVo;
import com.dongd.pms.pojo.vo.BrandVo;
import com.dongd.pms.service.IBrandService;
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
 * 品牌 前端控制器
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
@Tag(name = "品牌")
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/brand")
public class BrandController {

    private final IBrandService brandService;

    @PublicAccess
    @GetMapping("/page-by-category-id")
    @Operation(summary = "根据分类id获取品牌列表")
    public Result<List<BrandVo>> pageByCategoryId(Long categoryId,
                                                  @RequestParam(defaultValue = "1") Long current,
                                                  @RequestParam(defaultValue = "10") Long size) {
        return Result.success(brandService.pageByCategoryId(categoryId, current, size));
    }

    @PublicAccess
    @GetMapping("/list")
    @Operation(summary = "获取品牌列表")
    public Result<List<BrandVo>> list(@RequestParam(defaultValue = "1") Long current,
                                       @RequestParam(defaultValue = "100") Long size) {
        // 添加分页参数限制，防止返回过多数据
        size = Math.min(size, 100L);
        Page<Brand> page = brandService.lambdaQuery()
                .page(new Page<>(current, size));
        return Result.success(BeanUtil.copyToList(page.getRecords(), BrandVo.class));
    }

    @PublicAccess
    @GetMapping("/get-by-id/{id}")
    @Operation(summary = "根据id获取品牌详情")
    public Result<BrandDetailVo> getById(@PathVariable Long id) {
        return Result.success(brandService.getBrandDetailById(id));
    }

    @PublicAccess
    @GetMapping("/page")
    @Operation(summary = "分页获取品牌列表")
    public Result<PageResult<BrandVo>> page(@Validated BrandQo brandQo) {
        return Result.success(brandService.pageItem(brandQo));
    }

    @PreAuthorize("hasRole('USER')")
    @GetMapping("/followed-list")
    @Operation(summary = "获取当前用户关注的品牌列表")
    public Result<List<BrandVo>> followedList(@RequestParam(required = false) Long lastBrandId) {
        return Result.success(brandService.rollPageFollowedBrands(lastBrandId));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/remove-batch-by-ids")
    @Operation(summary = "根据ids批量删除品牌")
    public Result<Void> removeBatchByIds(@RequestBody @NotEmpty(message = "品牌ids不能为空") List<Long> ids) {
        return brandService.deleteBatchByIds(ids);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/save")
    @Operation(summary = "添加品牌")
    public Result<Void> save(@RequestBody @Validated(Insert.class) BrandDto brandDto) {
        return brandService.add(brandDto);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/update-by-id")
    @Operation(summary = "根据id更新品牌")
    public Result<Void> updateById(@RequestBody @Validated(Update.class) BrandDto brandDto) {
        return brandService.modifyById(brandDto);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/update-batch-status")
    @Operation(summary = "批量更新品牌状态")
    public Result<Void> updateBatchStatus(@RequestBody @NotEmpty(message = "品牌ids不能为空") List<Long> ids) {
        return brandService.updateBatchStatus(ids);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/upload-logo")
    @Operation(summary = "上传logo")
    public Result<String> uploadLogo(MultipartFile file) {
        return Result.success(brandService.uploadLogo(file));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/remove-logo")
    @Operation(summary = "删除logo")
    public Result<Void> removeLogo(@NotEmpty(message = "logo地址不能为空") String logo) {
        return brandService.removeLogo(logo);
    }
}
