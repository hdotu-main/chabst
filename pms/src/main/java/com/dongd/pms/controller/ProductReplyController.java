package com.dongd.pms.controller;


import com.dongd.common.pojo.annotation.PublicAccess;
import com.dongd.common.pojo.dto.crm.MessageDto;
import com.dongd.common.pojo.dto.pms.ProductReplyDto;
import com.dongd.common.pojo.qo.BaseRollQo;
import com.dongd.common.util.PageResult;
import com.dongd.common.util.Result;
import com.dongd.pms.pojo.entity.ProductReply;
import com.dongd.pms.pojo.qo.ProductReplyQo;
import com.dongd.pms.service.IProductReplyService;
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
 * 商品评价回复 前端控制器
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
@Tag(name = "商品评价回复")
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/product-reply")
public class ProductReplyController {

    private final IProductReplyService productReplyService;

    @PublicAccess
    @GetMapping("/page")
    @Operation(summary = "分页获取商品评价回复")
    public Result<PageResult<ProductReply>> page(@Validated ProductReplyQo productReplyQo) {
        return Result.success(productReplyService.pageItem(productReplyQo));
    }

    @PublicAccess
    @GetMapping("/rollPage")
    @Operation(summary = "滚动分页获取商品评价回复")
    public Result<List<ProductReply>> rollPage(@Validated BaseRollQo baseRollQo, Long productCommentId) {
        return Result.success(productReplyService.rollPageItem(baseRollQo, productCommentId));
    }

    @PreAuthorize("hasRole('USER')")
    @PostMapping("/add")
    @Operation(summary = "添加商品评价回复")
    public Result<Void> add(@RequestBody @Validated @NotNull(message = "商品评价回复不能为空") ProductReplyDto productReplyDto) {
        return productReplyService.add(productReplyDto);
    }

    @PreAuthorize("hasRole('USER')")
    @DeleteMapping("/delete/{id}")
    @Operation(summary = "删除商品评价回复")
    public Result<Void> delete(@PathVariable Long id) {
        return productReplyService.removeItem(id);
    }

    @PreAuthorize("hasRole('USER')")
    @GetMapping("/list-message-by-ids")
    @Operation(summary = "根据ids查询消息")
    public Result<List<MessageDto>> listMessageByIds(@RequestParam List<Long> ids) {
        return Result.success(productReplyService.listMessageByIds(ids));
    }
}
