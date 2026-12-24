package com.dongd.pms.controller;

import com.dongd.common.util.Result;
import com.dongd.pms.service.IFollowBrandService;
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
 * 品牌关注表 前端控制器
 * </p>
 *
 * @author Ascence
 * @since 2026-02-01
 */
@Tag(name = "品牌关注管理")
@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping("/follow-brand")
public class FollowBrandController {

    private final IFollowBrandService followBrandService;

    @PreAuthorize("hasRole('USER')")
    @PostMapping("/follow")
    @Operation(summary = "关注品牌")
    public Result<Void> followBrand(
            @Parameter(description = "品牌ID")
            @RequestParam
            @NotNull(message = "品牌ID不能为空")
            Long brandId) {
        return followBrandService.followBrand(brandId);
    }

    @PreAuthorize("hasRole('USER')")
    @PostMapping("/unfollow")
    @Operation(summary = "取消关注品牌")
    public Result<Void> unfollowBrand(
            @Parameter(description = "品牌ID")
            @RequestParam
            @NotNull(message = "品牌ID不能为空")
            Long brandId) {
        return followBrandService.unfollowBrand(brandId);
    }

    @PreAuthorize("hasRole('USER')")
    @GetMapping("/is-following")
    @Operation(summary = "查询是否关注该品牌")
    public Result<Boolean> isFollowing(
            @Parameter(description = "品牌ID")
            @RequestParam
            @NotNull(message = "品牌ID不能为空")
            Long brandId) {
        return Result.success(followBrandService.isFollowing(brandId));
    }

    @PreAuthorize("hasRole('USER')")
    @GetMapping("/followed-brand-ids")
    @Operation(summary = "获取用户关注的品牌ID列表")
    public Result<java.util.List<Long>> getFollowedBrandIds() {
        return Result.success(followBrandService.getFollowedBrandIds());
    }

    @PreAuthorize("hasRole('USER')")
    @GetMapping("/follow-count")
    @Operation(summary = "获取用户关注的品牌数量")
    public Result<Long> getFollowCount() {
        return Result.success(followBrandService.getFollowCount());
    }
}
