package com.dongd.search.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.dongd.common.util.Result;
import com.dongd.common.util.UserHolder;
import com.dongd.search.mapper.SearchHistoryMapper;
import com.dongd.search.pojo.entity.SearchHistory;
import com.dongd.search.service.ISearchHistoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * <p>
 * 搜索历史表 服务实现类
 * </p>
 *
 * @author Ascence
 * @since 2026-02-01
 */
@Service
@RequiredArgsConstructor
public class SearchHistoryServiceImpl extends ServiceImpl<SearchHistoryMapper, SearchHistory> implements ISearchHistoryService {

    /**
     * 搜索历史最大保存数量
     */
    private static final int MAX_HISTORY_COUNT = 20;

    @Override
    @Async("asyncExecutor")
    public void addSearchHistoryAsync(Long userId, String keyword) {
        if (userId == null) {
            return;
        }
        UserHolder.setUserId(userId);
        try {
            addSearchHistory(keyword);
        } finally {
            UserHolder.remove();
        }
    }

    @Override
    public Result<Void> addSearchHistory(String keyword) {
        Long userId = UserHolder.getUserId();
        if (userId == null) {
            return Result.error("用户未登录");
        }

        if (keyword == null || keyword.trim().isEmpty()) {
            return Result.error("搜索关键词不能为空");
        }

        // 去除首尾空格
        keyword = keyword.trim();

        // 查询该关键词是否已存在
        LambdaQueryWrapper<SearchHistory> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(SearchHistory::getUserId, userId)
                .eq(SearchHistory::getKeyword, keyword);
        SearchHistory existHistory = baseMapper.selectOne(queryWrapper);

        if (existHistory != null) {
            // 如果已存在，更新创建时间（相当于移动到最前面）
            existHistory.setCreateTime(LocalDateTime.now());
            baseMapper.updateById(existHistory);
        } else {
            // 如果不存在，插入新记录
            SearchHistory searchHistory = new SearchHistory();
            searchHistory.setUserId(userId);
            searchHistory.setKeyword(keyword);
            baseMapper.insert(searchHistory);

            // 检查历史记录数量，超过则删除最早的
            LambdaQueryWrapper<SearchHistory> countWrapper = new LambdaQueryWrapper<>();
            countWrapper.eq(SearchHistory::getUserId, userId);
            Long count = baseMapper.selectCount(countWrapper);

            if (count > MAX_HISTORY_COUNT) {
                // 查询最早的记录并删除
                LambdaQueryWrapper<SearchHistory> oldestWrapper = new LambdaQueryWrapper<>();
                oldestWrapper.eq(SearchHistory::getUserId, userId)
                        .orderByAsc(SearchHistory::getCreateTime)
                        .last("LIMIT 1");
                SearchHistory oldest = baseMapper.selectOne(oldestWrapper);
                if (oldest != null) {
                    baseMapper.deleteById(oldest.getId());
                }
            }
        }

        return Result.success();
    }

    @Override
    public Result<List<String>> getSearchHistoryList() {
        Long userId = UserHolder.getUserId();
        if (userId == null) {
            return Result.error("用户未登录");
        }

        LambdaQueryWrapper<SearchHistory> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(SearchHistory::getUserId, userId)
                .orderByDesc(SearchHistory::getCreateTime);

        List<SearchHistory> list = baseMapper.selectList(queryWrapper);

        List<String> keywords = list.stream()
                .map(SearchHistory::getKeyword)
                .collect(Collectors.toList());

        return Result.success(keywords);
    }

    @Override
    public Result<Void> clearSearchHistory() {
        Long userId = UserHolder.getUserId();
        if (userId == null) {
            return Result.error("用户未登录");
        }

        LambdaQueryWrapper<SearchHistory> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(SearchHistory::getUserId, userId);
        baseMapper.delete(queryWrapper);

        return Result.success();
    }

    @Override
    public Result<Void> deleteSearchHistory(Long id) {
        Long userId = UserHolder.getUserId();
        if (userId == null) {
            return Result.error("用户未登录");
        }

        // 确保只能删除自己的搜索历史
        LambdaQueryWrapper<SearchHistory> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(SearchHistory::getId, id)
                .eq(SearchHistory::getUserId, userId);
        SearchHistory history = baseMapper.selectOne(queryWrapper);

        if (history == null) {
            return Result.error("搜索历史记录不存在");
        }

        baseMapper.deleteById(id);
        return Result.success();
    }

    @Override
    public Result<List<String>> getHotSearchList(Integer limit) {
        // 默认返回 10 条热门搜索
        if (limit == null || limit <= 0) {
            limit = 10;
        }
        // 限制最大返回数量，防止数据量过大
        if (limit > 50) {
            limit = 50;
        }

        // 查询所有搜索历史记录
        LambdaQueryWrapper<SearchHistory> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.select(SearchHistory::getKeyword);
        queryWrapper.isNotNull(SearchHistory::getKeyword);
        queryWrapper.ne(SearchHistory::getKeyword, "");

        List<SearchHistory> allHistory = baseMapper.selectList(queryWrapper);

        // 统计每个关键词的搜索次数
        Map<String, Long> keywordCountMap = allHistory.stream()
                .map(SearchHistory::getKeyword)
                .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));

        // 按搜索次数降序排序，取前 limit 个
        List<String> hotKeywords = keywordCountMap.entrySet().stream()
                .sorted((e1, e2) -> e2.getValue().compareTo(e1.getValue()))
                .map(Map.Entry::getKey)
                .limit(limit)
                .collect(Collectors.toList());

        return Result.success(hotKeywords);
    }
}
