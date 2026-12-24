package com.dongd.oms.controller;


import com.dongd.common.pojo.dto.oms.CartDto;
import com.dongd.common.util.Result;
import com.dongd.common.util.UserHolder;
import com.dongd.common.valid.Insert;
import com.dongd.common.valid.Update;
import com.dongd.oms.pojo.entity.Cart;
import com.dongd.oms.pojo.vo.CartVo;
import com.dongd.oms.service.ICartService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * <p>
 * 购物车 前端控制器
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
@Tag(name = "购物车")
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/cart")
public class CartController {

    private final ICartService cartService;

    @PreAuthorize("hasRole('USER')")
    @GetMapping("/list-mine")
    @Operation(summary = "查询购物车列表")
    public Result<List<CartVo>> listByMemberId() {
        return cartService.listByMemberId();
    }

    @PreAuthorize("hasRole('USER')")
    @PostMapping("/add")
    @Operation(summary = "添加商品")
    public Result<Void> add(@RequestBody @Validated(Insert.class) @NotNull(message = "商品不能为null") CartDto cartDto) {
        return cartService.add(cartDto);
    }

    @PreAuthorize("hasRole('USER')")
    @PutMapping("/update-quantity")
    @Operation(summary = "更新数量")
    public Result<Void> updateQuantity(Long cartId, Integer quantity) {
        return cartService.updateQuantity(cartId, quantity);
    }

    @PreAuthorize("hasRole('USER')")
    @PutMapping("/update-specs")
    @Operation(summary = "更新规格")
    public Result<Void> updateSpecs(@RequestBody @Validated(Update.class) @NotNull(message = "cartDto不能为null") CartDto cartDto) {
        return cartService.updateSpecs(cartDto);
    }

    @PreAuthorize("hasRole('USER')")
    @DeleteMapping("/remove-by-id/{id}")
    @Operation(summary = "删除单个购物车商品")
    public Result<Void> removeById(@PathVariable Long id) {
        Long userId = UserHolder.getUserId();
        cartService.lambdaUpdate()
                .eq(Cart::getId, id)
                .eq(Cart::getMemberId, userId)
                .remove();
        cartService.evictCache(userId);
        return Result.success();
    }

    @PreAuthorize("hasRole('USER')")
    @DeleteMapping("/remove-by-ids")
    @Operation(summary = "删除购物车商品")
    public Result<Void> removeByIds(@RequestBody @NotEmpty List<Long> ids) {
        Long userId = UserHolder.getUserId();
        cartService.lambdaUpdate()
                .in(Cart::getId, ids)
                .eq(Cart::getMemberId, userId)
                .remove();
        cartService.evictCache(userId);
        return Result.success();
    }

    @PreAuthorize("hasRole('USER')")
    @DeleteMapping("/clear")
    @Operation(summary = "清空购物车")
    public Result<Void> clear() {
        Long userId = UserHolder.getUserId();
        cartService.lambdaUpdate()
                .eq(Cart::getMemberId, userId)
                .remove();
        cartService.evictCache(userId);
        return Result.success();
    }
}
