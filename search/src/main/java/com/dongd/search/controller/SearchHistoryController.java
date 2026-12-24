package com.dongd.search.controller;

import com.dongd.common.pojo.annotation.PublicAccess;
import com.dongd.common.util.Result;
import com.dongd.search.service.ISearchHistoryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * <p>
 * 搜索历史表 前端控制器
 * </p>
 *
 * @author Ascence
 * @since 2026-02-01
 */
@Validated
@RestController
@RequiredArgsConstructor
@Tag(name = "搜索历史管理")
@RequestMapping("/search-history")
public class SearchHistoryController {

    private final ISearchHistoryService searchHistoryService;

    @PreAuthorize("hasRole('USER')")
    @GetMapping("/list")
    @Operation(summary = "获取用户的搜索历史列表")
    public Result<List<String>> getSearchHistoryList() {
        return searchHistoryService.getSearchHistoryList();
    }

    @PreAuthorize("hasRole('USER')")
    @PostMapping("/add")
    @Operation(summary = "添加搜索历史")
    public Result<Void> addSearchHistory(
            @Parameter(description = "搜索关键词")
            @RequestParam
            @NotEmpty(message = "搜索关键词不能为空")
            String keyword) {
        return searchHistoryService.addSearchHistory(keyword);
    }

    @PreAuthorize("hasRole('USER')")
    @DeleteMapping("/clear")
    @Operation(summary = "清空用户的搜索历史")
    public Result<Void> clearSearchHistory() {
        return searchHistoryService.clearSearchHistory();
    }

    @PreAuthorize("hasRole('USER')")
    @DeleteMapping("/delete/{id}")
    @Operation(summary = "删除指定的搜索历史记录")
    public Result<Void> deleteSearchHistory(
            @Parameter(description = "搜索历史ID")
            @PathVariable
            @NotNull(message = "搜索历史ID不能为空")
            Long id) {
        return searchHistoryService.deleteSearchHistory(id);
    }

    @PublicAccess
    @GetMapping("/hot")
    @Operation(summary = "获取热门搜索关键词", description = "根据所有用户的搜索历史统计热门搜索")
    public Result<List<String>> getHotSearchList(
            @Parameter(description = "返回数量限制，默认10，最大50")
            @RequestParam(required = false)
            @Min(value = 1, message = "返回数量不能小于1")
            @Max(value = 50, message = "返回数量不能大于50")
            Integer limit) {
        return searchHistoryService.getHotSearchList(limit);
    }
}
