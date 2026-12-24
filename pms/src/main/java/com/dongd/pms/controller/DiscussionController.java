package com.dongd.pms.controller;


import cn.hutool.core.bean.BeanUtil;
import com.dongd.common.pojo.annotation.PublicAccess;
import com.dongd.common.pojo.dto.crm.MessageDto;
import com.dongd.common.pojo.dto.pms.DiscussionDto;
import com.dongd.common.pojo.dto.pms.DiscussionDetailDto;
import com.dongd.common.util.Result;
import com.dongd.pms.pojo.entity.Discussion;
import com.dongd.pms.pojo.vo.DiscussionVo;
import com.dongd.pms.service.IDiscussionService;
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
 * 商品讨论 前端控制器
 * </p>
 *
 * @author Ascence
 * @since 2026-01-21
 */
@Validated
@RestController
@Tag(name = "商品讨论")
@RequiredArgsConstructor
@RequestMapping("/discussion")
public class DiscussionController {

    private final IDiscussionService discussionService;

    @PublicAccess
    @GetMapping("/page")
    @Operation(summary = "滚动分页查询商品讨论")
    public Result<List<DiscussionVo>> page(Long current, Long productId) {
        return Result.success(discussionService.pageItem(current, productId));
    }

    @PublicAccess
    @GetMapping("/pageReply")
    @Operation(summary = "滚动分页查询商品讨论回复")
    public Result<List<DiscussionVo>> pageReply(Long current, Long ownerId) {
        return Result.success(discussionService.pageReply(current, ownerId));
    }

    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    @DeleteMapping("/remove-by-id/{id}")
    @Operation(summary = "删除商品讨论")
    public Result<Void> removeById(@PathVariable Long id) {
        return discussionService.removeItem(id);
    }

    @PreAuthorize("hasRole('USER')")
    @PostMapping("/add")
    @Operation(summary = "添加商品讨论")
    public Result<Void> add(@RequestBody @NotNull DiscussionDto discussionDto) {
        return discussionService.add(discussionDto);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/upate-like-count")
    @Operation(summary = "更新商品讨论点赞数")
    public Result<Void> updateLikeCount(Long id, Integer data) {
        discussionService.lambdaUpdate()
                .eq(Discussion::getId, id)
                .setIncrBy(Discussion::getLikeCount, data)
                .update();
        return Result.success();
    }

    @PublicAccess
    @GetMapping("/list-by-ids")
    @Operation(summary = "根据ids查询商品讨论")
    public Result<List<DiscussionDetailDto>> listByIds(@RequestParam List<Long> ids) {
        return Result.success(BeanUtil.copyToList(discussionService.listByIds(ids), DiscussionDetailDto.class));
    }

    @PublicAccess
    @GetMapping("/list-message-by-ids-discussion")
    @Operation(summary = "根据ids查询discussion-message")
    public Result<List<MessageDto>> listMessageByIdsDiscussion(@RequestParam List<Long> ids) {
        return Result.success(discussionService.listMessageByIdsDiscussion(ids));
    }

    @PublicAccess
    @GetMapping("/list-message-by-ids-reply")
    @Operation(summary = "根据ids查询discussion-reply-message")
    public Result<List<MessageDto>> listMessageByIdsReply(@RequestParam List<Long> ids) {
        return Result.success(discussionService.listMessageByIdsReply(ids));
    }
}
