package com.dongd.oms.feign;

import com.dongd.common.pojo.dto.sms.CouponDto;
import com.dongd.common.pojo.dto.sms.FullReductionDto;
import com.dongd.common.pojo.dto.sms.LadderDto;
import com.dongd.common.util.Result;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.constraints.NotEmpty;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@FeignClient("sms")
public interface SmsFeignService {

    @PostMapping("/sms/full-reduction/save-batch")
    @Operation(summary = "批量保存商品满减")
    Result<Void> saveBatchFullReduction(@RequestBody @Validated @NotEmpty(message = "商品满减不能为空") List<FullReductionDto> fullReductionDTOS);

    @DeleteMapping("/sms/full-reduction/remove-batch-by-product-ids")
    @Operation(summary = "根据商品ids批量删除商品满减")
    Result<Void> removeBatchFullReductionByProductId(@RequestBody @NotEmpty(message = "商品id不能为空") List<Long> productIds);

    @PostMapping("/sms/ladder/save-batch")
    @Operation(summary = "批量保存商品阶梯价格")
    Result<Void> saveBatchLadder(@RequestBody @Validated @NotEmpty(message = "商品阶梯价格不能为空") List<LadderDto> ladderDTOList);

    @DeleteMapping("/sms/ladder/remove-batch-by-product-ids")
    @Operation(summary = "根据商品ids批量删除商品阶梯价格")
    Result<Void> removeBatchLadderByProductIds(@RequestBody @NotEmpty(message = "商品id不能为空") List<Long> productIds);

    @GetMapping("/sms/full-reduction/list-by-product-id")
    @Operation(summary = "根据商品id查询商品满减")
    Result<List<FullReductionDto>> listFullReductionByProductId(@RequestParam Long productId);

    @GetMapping("/sms/ladder/list-by-product-id")
    @Operation(summary = "根据商品id查询商品阶梯价格")
    Result<List<LadderDto>> listLadderByProductId(@RequestParam Long productId);

    @GetMapping("/sms/flash-product-relation/page-product-ids-by-promotion-and-session")
    @Operation(summary = "通过促销和会话查询商品ID分页")
    Result<List<Long>> pageProductIdsByPromotionAndSession(@RequestParam Long current, @RequestParam Long flashId, @RequestParam Long flashSessionId);

    @GetMapping("/sms/coupon/list-whole-by-user-id")
    @Operation(summary = "根据用户id获取全场优惠券列表")
    Result<List<CouponDto>> listWholeByUserId(@RequestParam Long userId);

    @GetMapping("/sms/coupon/get-detail-by-id/{id}")
    @Operation(summary = "根据id获取优惠券详情")
    Result<CouponDto> getDetailById(@PathVariable Long id);

    @PutMapping("/sms/coupon-member-relation/subtract")
    @Operation(summary = "优惠券使用")
    Result<Void> subtract(@RequestParam Long memberId, @RequestParam Long couponId);

    @PutMapping("/sms/coupon-member-relation/add")
    @Operation(summary = "优惠券领取")
    Result<Void> add(@RequestParam Long memberId, @RequestParam Long couponId);

    @GetMapping("/sms/flash-product-relation/judge-flash-status")
    @Operation(summary = "判断秒杀商品是否在秒杀时间段内")
    Result<Boolean> judgeFlashStatus(
            @RequestParam("productId") Long productId,
            @RequestParam("flashPromotionId") Long flashPromotionId,
            @RequestParam("flashPromotionSessionId") Long flashPromotionSessionId
    );
}
