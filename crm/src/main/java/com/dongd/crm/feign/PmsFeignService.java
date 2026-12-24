package com.dongd.crm.feign;

import com.dongd.common.pojo.dto.crm.MessageDto;
import com.dongd.common.pojo.dto.pms.CategoryDto;
import com.dongd.common.pojo.dto.pms.DiscussionDetailDto;
import com.dongd.common.pojo.dto.pms.ProductDto;
import com.dongd.common.util.Result;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@FeignClient("pms")
public interface PmsFeignService {

    @GetMapping("/pms/category/list-level-one")
    @Operation(summary = "获取所有第一级分类")
    Result<List<CategoryDto>> listLevelOne();

    @GetMapping("/pms/category/get-by-id/{id}")
    @Operation(summary = "根据Id获取分类")
    Result<CategoryDto> getById(@PathVariable Long id);

    @GetMapping("/pms/product/get-by-id/{id}")
    @Operation(summary = "通过id查询商品")
    Result<ProductDto> getProductById(@PathVariable Long id);

    @PutMapping("/pms/discussion/upate-like-count")
    @Operation(summary = "更新商品讨论点赞数")
    Result<Void> updateLikeCount(@RequestParam("id") Long id, @RequestParam("data") Integer data);

    @GetMapping("/pms/discussion/list-by-ids")
    @Operation(summary = "根据ids查询商品讨论")
    Result<List<DiscussionDetailDto>> listByIds(@RequestParam("ids") List<Long> ids);

    @GetMapping("/pms/product-reply/list-message-by-ids")
    @Operation(summary = "根据ids查询消息")
    Result<List<MessageDto>> listMessageByIds(@RequestParam("ids") List<Long> ids);

    @GetMapping("/pms/discussion/list-message-by-ids-discussion")
    @Operation(summary = "根据ids查询discussion-message")
    Result<List<MessageDto>> listMessageByIdsDiscussion(@RequestParam("ids") List<Long> ids);

    @GetMapping("/pms/discussion/list-message-by-ids-reply")
    @Operation(summary = "根据ids查询discussion-reply-message")
    Result<List<MessageDto>> listMessageByIdsReply(@RequestParam("ids") List<Long> ids);
}
