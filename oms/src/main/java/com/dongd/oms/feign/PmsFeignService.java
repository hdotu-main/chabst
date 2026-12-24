package com.dongd.oms.feign;

import com.dongd.common.pojo.dto.crm.MessageDto;
import com.dongd.common.pojo.dto.pms.CategoryDto;
import com.dongd.common.pojo.dto.pms.DiscussionDetailDto;
import com.dongd.common.pojo.dto.pms.ProductDto;
import com.dongd.common.pojo.dto.pms.SkuProductDto;
import com.dongd.common.pojo.dto.pms.SkuStockDto;
import com.dongd.common.util.Result;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.constraints.NotEmpty;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@FeignClient("pms")
public interface PmsFeignService {

    @GetMapping("/pms/category/list-level-one")
    @Operation(summary = "获取所有第一级分类")
    Result<List<CategoryDto>> listLevelOne();

    @GetMapping("/pms/category/get-by-id/{id}")
    @Operation(summary = "根据Id获取分类")
    Result<CategoryDto> getCategoryById(@PathVariable Long id);

    @GetMapping("/pms/product/get-by-id/{id}")
    @Operation(summary = "通过id查询商品")
    Result<ProductDto> getProductById(@PathVariable Long id);

    @PutMapping("/pms/discussion/upate-like-count")
    @Operation(summary = "更新商品讨论点赞数")
    Result<Void> updateLikeCount(@RequestParam Long id, @RequestParam Integer data);

    @GetMapping("/pms/discussion/list-by-ids")
    @Operation(summary = "根据ids查询商品讨论")
    Result<List<DiscussionDetailDto>> listByIds(@RequestParam List<Long> ids);

    @GetMapping("/pms/product-reply/list-message-by-ids")
    @Operation(summary = "根据ids查询消息")
    Result<List<MessageDto>> listMessageByIds(@RequestParam List<Long> ids);

    @GetMapping("/pms/discussion/list-message-by-ids-discussion")
    @Operation(summary = "根据ids查询discussion-message")
    Result<List<MessageDto>> listMessageByIdsDiscussion(@RequestParam List<Long> ids);

    @GetMapping("/pms/discussion/list-message-by-ids-reply")
    @Operation(summary = "根据ids查询discussion-reply-message")
    Result<List<MessageDto>> listMessageByIdsReply(@RequestParam List<Long> ids);

    @GetMapping("/pms/product/list-weight-by-ids")
    @Operation(summary = "通过ids查询商品重量")
    Result<List<BigDecimal>> listWeightByIds(@RequestParam List<Long> ids);

    @GetMapping("/pms/product/count-by-freight-id")
    @Operation(summary = "统计使用指定运费模板的商品数量")
    Result<Long> countByFreightId(@RequestParam Long freightId);

    @PostMapping("/pms/sku-stock/save-batch")
    @Operation(summary = "批量保存商品sku库存")
    Result<Void> saveBatch(@RequestBody @Validated @NotEmpty(message = "商品sku库存不能为空") List<SkuStockDto> skuStockDTOList);

    @DeleteMapping("/pms/sku-stock/remove-batch-by-product-ids")
    @Operation(summary = "根据商品ids批量删除商品sku库存")
    Result<Void> removeBatchByProductIds(@RequestBody @NotEmpty(message = "商品id不能为空") List<Long> productIds);

    @GetMapping("/pms/sku-stock/list-by-product-id")
    @Operation(summary = "根据商品id查询商品sku库存")
    Result<List<SkuStockDto>> listByProductId(@RequestParam Long productId);

    @GetMapping("/pms/sku-stock/judge-stock")
    @Operation(summary = "判断商品库存")
    Result<Boolean> judgeStock(@RequestParam List<Long> skuIds, @RequestParam List<Integer> quantities);

    @GetMapping("/pms/sku-stock/get-by-id")
    @Operation(summary = "根据id查询商品sku库存")
    Result<SkuStockDto> getById(@RequestParam Long id);

    @GetMapping("/pms/sku-stock/get-product-by-sku-id")
    @Operation(summary = "根据sku id查询sku与商品基础信息")
    Result<SkuProductDto> getProductBySkuId(@RequestParam Long skuId);

    @PutMapping("/pms/sku-stock/update-stock")
    @Operation(summary = "批量修改库存")
    Result<Void> updateStock(@RequestBody List<Long> skuIds, @RequestParam List<Integer> quantities, @RequestParam Integer action);
}
