package com.dongd.pms.controller;


import com.dongd.common.pojo.annotation.PublicAccess;
import com.dongd.common.pojo.dto.pms.ProductCommentDto;
import com.dongd.common.pojo.qo.BaseRollQo;
import com.dongd.common.util.PageResult;
import com.dongd.common.util.Result;
import com.dongd.pms.pojo.entity.ProductComment;
import com.dongd.pms.pojo.qo.ProductCommentQo;
import com.dongd.pms.pojo.qo.ProductCommentRollQo;
import com.dongd.pms.pojo.vo.ProductCommentRatingVo;
import com.dongd.pms.service.IProductCommentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * <p>
 * 商品评价 前端控制器
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
@Tag(name = "商品评价")
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/product-comment")
public class ProductCommentController {

    private final IProductCommentService productCommentService;

    @PublicAccess
    @GetMapping("/page")
    @Operation(summary = "分页查询商品评价")
    public Result<PageResult<ProductComment>> page(@Validated ProductCommentQo productCommentQo) {
        return Result.success(productCommentService.pageItem(productCommentQo));
    }

    @PublicAccess
    @GetMapping("/rollPageByProductId")
    @Operation(summary = "根据商品id滚动分页查询商品评价")
    public Result<List<ProductComment>> rollPage(@Validated ProductCommentRollQo productCommentRollQo) {
        return Result.success(productCommentService.rollPageItem(productCommentRollQo));
    }

    @PublicAccess
    @GetMapping("/rollPageFromCurrentMember")
    @Operation(summary = "滚动分页查询当前用户的商品评价")
    public Result<List<ProductComment>> rollPageFromCurrentMember(@Validated BaseRollQo baseRollQo) {
        return Result.success(productCommentService.rollPageItemFromCurrentMember(baseRollQo));
    }

    @PublicAccess
    @GetMapping("/getCommentRating/{productId}")
    @Operation(summary = "获取商品评价评分")
    public Result<ProductCommentRatingVo> getCommentRating(@PathVariable Long productId) {
        return Result.success(productCommentService.getCommentRating(productId));
    }

    @PreAuthorize("hasRole('USER')")
    @PostMapping("/add")
    @Operation(summary = "添加商品评价")
    public Result<Void> add(@Validated @RequestBody @NotNull(message = "商品评价信息不能为空") ProductCommentDto productCommentDto) {
        return productCommentService.add(productCommentDto);
    }

    @PreAuthorize("hasRole('USER')")
    @GetMapping("/commentedProductIds/{orderId}")
    @Operation(summary = "查询当前用户在某订单中已评价的商品id")
    public Result<List<Long>> getCommentedProductIds(@PathVariable Long orderId) {
        return Result.success(productCommentService.getCommentedProductIds(orderId));
    }
}
