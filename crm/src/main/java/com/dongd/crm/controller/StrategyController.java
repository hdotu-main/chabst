package com.dongd.crm.controller;


import cn.hutool.core.bean.BeanUtil;
import com.dongd.common.pojo.annotation.PublicAccess;
import com.dongd.common.pojo.dto.crm.StrategyDto;
import com.dongd.common.pojo.dto.crm.StrategySearchDto;
import com.dongd.common.util.PageResult;
import com.dongd.common.util.Result;
import com.dongd.crm.pojo.qo.StrategyTopicQo;
import com.dongd.crm.pojo.entity.Strategy;
import com.dongd.crm.pojo.entity.Topic;
import com.dongd.crm.pojo.vo.StrategyAuditVo;
import com.dongd.crm.pojo.vo.StrategyDetailVo;
import com.dongd.crm.pojo.vo.StrategyHistoryVo;
import com.dongd.crm.pojo.vo.StrategyVo;
import com.dongd.crm.service.IStrategyService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * <p>
 * 攻略 前端控制器
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
@Tag(name = "攻略")
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/strategy")
public class StrategyController {

    private final IStrategyService strategyService;

    @PublicAccess
    @GetMapping("/recommend")
    @Operation(summary = "滚动分页查询推荐攻略")
    public Result<List<StrategyVo>> rollPageRecommend(
            @Parameter(description = "上一次搜索的最后一条攻略id") Long lastStrategyId) {
        return Result.success(strategyService.rollPageRecommend(lastStrategyId));
    }

    @PreAuthorize("hasRole('USER')")
    @GetMapping("/rollPageFavorite")
    @Operation(summary = "滚动分页查询收藏攻略")
    public Result<List<StrategyVo>> rollPageFavorite(
            @Parameter(description = "上一次搜索的最后一条攻略的收藏时间") LocalDateTime lastTime) {
        return Result.success(strategyService.rollPageFavorite(lastTime));
    }

    @PublicAccess
    @GetMapping("/rollPageByTopicId")
    @Operation(summary = "滚动分页查询话题下的攻略")
    public Result<List<StrategyVo>> rollPageByTopicId(@Validated StrategyTopicQo strategyTopicQo) {
        return Result.success(strategyService.rollPageByTopicId(strategyTopicQo));
    }

    @PreAuthorize("hasRole('USER')")
    @PostMapping("/uploadPicture")
    @Operation(summary = "上传攻略内容图片")
    public Result<Map<String, Object>> uploadPicture(
            MultipartFile file,
            Long strategyId) throws Exception {
        return strategyService.uploadPicture(file, strategyId);
    }

    @PreAuthorize("hasRole('USER')")
    @GetMapping("/recommendTopics")
    @Operation(summary = "根据已上传图片推荐话题")
    public Result<List<Topic>> recommendTopics(Long pictureId) {
        return strategyService.recommendTopics(pictureId);
    }

    @PreAuthorize("hasRole('USER')")
    @DeleteMapping("/deletePicture")
    @Operation(summary = "删除图片")
    public Result<Void> deletePicture(@NotEmpty(message = "图片不能为空") String url, Long strategyId) {
        return strategyService.deletePicture(url, strategyId);
    }

    @PreAuthorize("hasRole('USER')")
    @DeleteMapping("/removeById")
    @Operation(summary = "根据id删除攻略")
    public Result<Void> removeById(Long strategyId) {
        return strategyService.removeStrategyById(strategyId);
    }

    @PreAuthorize("hasRole('USER')")
    @DeleteMapping("/removeByIds")
    @Operation(summary = "批量删除攻略")
    public Result<Void> removeByIds(@RequestBody @NotEmpty(message = "攻略ID不能为空") List<Long> strategyIds) {
        return strategyService.removeStrategyByIds(strategyIds);
    }

    @PreAuthorize("hasRole('USER')")
    @PostMapping("/add")
    @Operation(summary = "添加攻略")
    public Result<Long> add() {
        return strategyService.addStrategy();
    }

    @PreAuthorize("hasRole('USER')")
    @PutMapping("/update")
    @Operation(summary = "更新攻略")
    public Result<Void> update(@RequestBody @Validated @NotNull(message = "攻略不能为空") StrategyDto strategyDto) {
        return strategyService.updateStrategy(strategyDto);
    }

    @PreAuthorize("hasRole('USER')")
    @PostMapping("/publish")
    @Operation(summary = "发布攻略")
    public Result<Void> publish(Long strategyId) {
        return strategyService.publish(strategyId);
    }

    @PreAuthorize("hasRole('USER')")
    @GetMapping("/auditStatus")
    @Operation(summary = "查询攻略审核状态")
    public Result<StrategyAuditVo> getAuditStatus(Long strategyId) {
        return strategyService.getAuditStatus(strategyId);
    }

    @PublicAccess
    @GetMapping("/getDetail")
    @Operation(summary = "获取攻略详情")
    public Result<StrategyDetailVo> getDetail(Long strategyId) {
        return strategyService.getDetail(strategyId);
    }

    @PublicAccess
    @GetMapping("/rollPageByCategoryId")
    @Operation(summary = "滚动分页查询分类下的攻略")
    public Result<List<StrategyVo>> rollPageByCategoryId(
            @NotNull(message = "请选择分类") Long categoryId,
            @Parameter(description = "上最后一次查询的最后一条攻略id") Long lastStrategyId) {
        return Result.success(strategyService.rollPageByCategoryId(categoryId, lastStrategyId));
    }

    @PreAuthorize("hasRole('USER')")
    @PostMapping("/initReceiver")
    @Operation(summary = "初始化收件箱")
    public Result<Void> initReceiver() {
        strategyService.initReceiver();
        return Result.success();
    }

    @PreAuthorize("hasRole('USER')")
    @GetMapping("/rollPageMine")
    @Operation(summary = "滚动分页查询用户发布的攻略（不传memberId则查询自己）")
    public Result<List<StrategyVo>> rollPageMine(
            @Parameter(description = "排序方式：time-按时间，like-按点赞") @RequestParam(required = false, defaultValue = "time") String sortType,
            @Parameter(description = "排序方向：desc-倒序，asc-正序") @RequestParam(required = false, defaultValue = "desc") String order,
            @Parameter(description = "上一次查询的最后一条攻略的创建时间") @RequestParam(required = false) LocalDateTime lastCreateTime,
            @Parameter(description = "上一次查询的最后一条攻略的点赞数") @RequestParam(required = false) Long lastLikeCount,
            @Parameter(description = "上一次查询的最后一条攻略ID") @RequestParam(required = false) Long lastId,
            @Parameter(description = "目标用户ID（查看他人攻略时传入）") @RequestParam(required = false) Long memberId) {
        return Result.success(strategyService.rollPageMine(sortType, order, lastCreateTime, lastLikeCount, lastId, memberId));
    }

    @PublicAccess
    @GetMapping("/rollPageByMemberId")
    @Operation(summary = "滚动分页查询用户攻略")
    public Result<List<StrategyVo>> rollPageByUserId(
            @Parameter(description = "用户ID") Long memberId,
            @Parameter(description = "上一次查询的最后一条攻略的创建时间") @RequestParam(required = false) LocalDateTime lastCreateTime) {
        return Result.success(strategyService.rollPageByMemberId(memberId, lastCreateTime));
    }

    @PreAuthorize("hasRole('USER')")
    @GetMapping("/rollPageHistory")
    @Operation(summary = "滚动分页查询浏览历史")
    public Result<List<StrategyHistoryVo>> rollPageHistory(
            @Parameter(description = "上最后一次查询的最后一条攻略的时间") Long lastTime) {
        return Result.success(strategyService.rollPageHistory(lastTime));
    }

    @PreAuthorize("hasRole('USER')")
    @DeleteMapping("/clearHistory")
    @Operation(summary = "清空攻略浏览历史")
    public Result<Void> clearHistory() {
        strategyService.clearHistory();
        return Result.success();
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/list-all")
    @Operation(summary = "查询所有攻略")
    public Result<List<StrategySearchDto>> listAll() {
        return Result.success(strategyService.listAllSearchDto());
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/admin/page")
    @Operation(summary = "后台分页查询攻略")
    public Result<PageResult<Strategy>> adminPage(
            @RequestParam(defaultValue = "1") Long current,
            @RequestParam(defaultValue = "10") Long size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status) {
        return Result.success(strategyService.adminPage(current, size, keyword, status));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/admin/audit")
    @Operation(summary = "后台人工审核攻略")
    public Result<Void> adminAudit(@RequestParam Long id,
                                   @RequestParam Integer status,
                                   @RequestParam(required = false) Integer violationReason) {
        return strategyService.adminAudit(id, status, violationReason);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/admin/remove")
    @Operation(summary = "后台批量删除攻略")
    public Result<Void> adminRemove(@RequestBody @NotEmpty(message = "攻略ID不能为空") List<Long> ids) {
        return strategyService.adminRemoveByIds(ids);
    }

    @PublicAccess
    @GetMapping("/get-one/{id}")
    @Operation(summary = "查询单个攻略")
    public Result<StrategySearchDto> getOne(@PathVariable Long id) {
        return Result.success(strategyService.getOneSearchDto(id));
    }

    @PublicAccess
    @GetMapping("/get-hots-by-product-id/{productId}")
    @Operation(summary = "根据商品ID获取热门攻略封面列表", description = "按热度排序（点赞+评论+收藏），最多返回9条")
    public Result<List<String>> getHotStrategyCoversByProductId(@PathVariable Long productId) {
        return strategyService.getHotStrategyCoversByProductId(productId);
    }

    @PublicAccess
    @GetMapping("/rollPageByProductId")
    @Operation(summary = "根据商品ID滚动分页查询攻略")
    public Result<List<StrategyVo>> rollPageByProductId(
            @NotNull(message = "商品ID不能为空") Long productId,
            @Parameter(description = "上一次查询的最后一条攻略id") Long lastStrategyId) {
        return Result.success(strategyService.rollPageByProductId(productId, lastStrategyId));
    }

    @PreAuthorize("hasRole('USER')")
    @GetMapping("/page-follow")
    @Operation(summary = "分页查询用户关注的攻略")
    public Result<List<StrategyVo>> pageFollow(Long current) {
        return Result.success(strategyService.pageFollow(current));
    }
}
