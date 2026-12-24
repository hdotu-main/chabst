package com.dongd.sms.controller;


import com.dongd.common.pojo.annotation.PublicAccess;
import com.dongd.common.pojo.dto.sms.CouponDto;
import com.dongd.common.util.PageResult;
import com.dongd.common.util.Result;
import com.dongd.common.util.UserHolder;
import com.dongd.sms.pojo.entity.Coupon;
import com.dongd.common.valid.Insert;
import com.dongd.common.valid.Update;
import com.dongd.sms.pojo.qo.CouponQo;
import com.dongd.sms.pojo.vo.CouponVo;
import com.dongd.sms.service.ICouponService;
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
 * 优惠券 前端控制器
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
@Tag(name = "优惠券")
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/coupon")
public class CouponController {

    private final ICouponService couponService;

    @PublicAccess
    @GetMapping("/get-detail-by-id/{id}")
    @Operation(summary = "根据id获取优惠券详情")
    public Result<CouponVo> getDetailById(@PathVariable Long id) {
        return Result.success(couponService.getDetailById(id));
    }

    @PublicAccess
    @GetMapping("/page")
    @Operation(summary = "分页获取优惠券列表")
    public Result<PageResult<Coupon>> page(@Validated CouponQo couponQo) {
        return couponService.pageItem(couponQo);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/save")
    @Operation(summary = "保存优惠券")
    public Result<Void> save(@RequestBody @Validated(Insert.class) CouponDto couponDto) {
        return couponService.add(couponDto);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/update-by-id")
    @Operation(summary = "根据id更新优惠券")
    public Result<Void> updateById(@RequestBody @Validated(Update.class) CouponDto couponDto) {
        return couponService.modifyById(couponDto);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("remove-batch-by-ids")
    @Operation(summary = "批量删除优惠券")
    public Result<Void> removeBatchByIds(@RequestBody @NotEmpty(message = "ids不能为空") List<Long> ids) {
        return couponService.deleteBatchByIds(ids);
    }

    @PreAuthorize("hasRole('USER')")
    @GetMapping("/list-whole-by-user-id")
    @Operation(summary = "根据用户id获取全场优惠券列表")
    public Result<List<CouponDto>> listWholeByUserId() {
        return couponService.listWholeByUserId(UserHolder.getUserId());
    }
}
