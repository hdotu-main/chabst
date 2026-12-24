package com.dongd.crm.controller;


import com.dongd.common.util.Result;
import com.dongd.crm.service.IFavoriteStrategyService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * <p>
 * 收藏的博客 前端控制器
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
@Tag(name = "收藏的博客")
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/favorite-strategy")
public class FavoriteStrategyController {

    private final IFavoriteStrategyService favoriteStrategyService;

    @PreAuthorize("hasRole('USER')")
    @PostMapping
    @Operation(summary = "收藏攻略")
    public Result<Void> favorite(Long strategyId) {
        return favoriteStrategyService.favorite(strategyId);
    }
}
