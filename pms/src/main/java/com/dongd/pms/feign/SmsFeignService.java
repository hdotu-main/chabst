package com.dongd.pms.feign;

import com.dongd.common.pojo.dto.pms.SubjectProductRelationDto;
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

    @PostMapping("/sms/subject-product-relation/save-batch")
    @Operation(summary = "批量保存专题商品关系")
    Result<Void> saveBatch(@RequestBody @Validated @NotEmpty(message = "专题商品关系不能为空") List<SubjectProductRelationDto> subjectProductRelationDTOList);

    @DeleteMapping("/sms/subject-product-relation/remove-batch-by-product-ids")
    @Operation(summary = "根据商品ids批量删除专题商品关系")
    Result<Void> removeBatchByProductIds(@RequestBody @NotEmpty(message = "商品id不能为空") List<Long> productIds);

    @GetMapping("/sms/subject-product-relation/list-by-product-id")
    @Operation(summary = "根据商品id查询专题商品关系")
    Result<List<SubjectProductRelationDto>> listByProductId(@RequestParam Long productId);

    @GetMapping("/sms/subject-product-relation/list-product-ids-by-subject-id/{id}")
    @Operation(summary = "根据专题id查询商品ids")
    Result<List<Long>> listProductIdsBySubjectId(@PathVariable Long id);
}
