package com.dongd.oms.controller;

import cn.hutool.core.bean.BeanUtil;
import com.dongd.common.pojo.dto.oms.OrderReturnDto;
import com.dongd.common.util.Result;
import com.dongd.oms.pojo.entity.OrderReturn;
import com.dongd.oms.service.IOrderReturnService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * <p>
 * 订单退货 前端控制器
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
@Tag(name = "订单退货")
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/order-return")
public class OrderReturnController {

    private final IOrderReturnService orderReturnService;

    @PreAuthorize("hasRole('USER')")
    @PostMapping("/return")
    @Operation(summary = "退货")
    public Result<Void> returnItem(@RequestBody @Validated @NotNull(message = "订单退货信息不能为空") OrderReturnDto orderReturnDto) {
        return orderReturnService.returnItem(orderReturnDto);
    }

    @PreAuthorize("hasRole('USER')")
    @PostMapping("/upload")
    @Operation(summary = "上传证据图片")
    public Result<String> upload(MultipartFile file) {
        return orderReturnService.upload(file);
    }

    @PreAuthorize("hasRole('USER')")
    @DeleteMapping("/remove-file")
    @Operation(summary = "删除证据图片")
    public Result<Void> removeFile(@RequestParam String url) {
        return orderReturnService.removeFile(url);
    }

    @PreAuthorize("hasRole('USER')")
    @GetMapping("/my-page")
    @Operation(summary = "分页查询当前用户的退货记录")
    public Result<List<OrderReturn>> myPage(Long current, @RequestParam(required = false) Integer status) {
        return Result.success(orderReturnService.pageMyReturn(current, status));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/page")
    @Operation(summary = "分页查询订单退货")
    public Result<List<OrderReturn>> page(Long current, @RequestParam(required = false) Integer status) {
        return Result.success(orderReturnService.pageReturn(current, status));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/remove-batch")
    @Operation(summary = "批量删除订单退货")
    public Result<Void> removeBatch(@RequestBody @NotNull(message = "订单退货id不能为空") List<Long> ids) {
        orderReturnService.removeBatchByIds(ids);
        return Result.success();
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/update-status")
    @Operation(summary = "修改订单退货状态")
    public Result<Void> updateStatus(@RequestBody @NotNull(message = "订单退货id不能为空") OrderReturnDto orderReturnDto) {
        if (orderReturnDto.getId() == null) {
            return Result.error("订单退货id不能为空");
        }
        orderReturnService.updateById(BeanUtil.copyProperties(orderReturnDto, OrderReturn.class));
        return Result.success();
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/approve")
    @Operation(summary = "审核通过退货并退款")
    public Result<Void> approveReturn(@RequestParam @NotNull(message = "退货记录id不能为空") Long orderReturnId) {
        return orderReturnService.approveReturn(orderReturnId);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/reject")
    @Operation(summary = "拒绝退货申请")
    public Result<Void> rejectReturn(@RequestParam @NotNull(message = "退货记录id不能为空") Long orderReturnId,
                                      @RequestParam @NotNull(message = "拒绝原因不能为空") String rejectReason) {
        return orderReturnService.rejectReturn(orderReturnId, rejectReason);
    }
}
