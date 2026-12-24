package com.dongd.crm.controller;


import com.dongd.common.util.Result;
import com.dongd.crm.service.IFavoriteProductService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * <p>
 *  前端控制器
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
@Tag(name = "收藏商品")
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/favorite-product")
public class FavoriteProductController {

    private final IFavoriteProductService favoriteProductService;

    @PreAuthorize("hasRole('USER')")
    @PostMapping("/add/{id}")
    @Operation(summary = "添加收藏商品")
    public Result<Void> addFavoriteProduct(@PathVariable Long id) {
        return favoriteProductService.add(id);
    }

    @PreAuthorize("hasRole('USER')")
    @GetMapping("/list-favorite-product-ids")
    @Operation(summary = "获取收藏商品id列表")
    public Result<List<Long>> listFavoriteProductIds() {
        return Result.success(favoriteProductService.listFavoriteProductIds());
    }
}
