package com.dongd.search.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.dongd.common.util.Result;
import com.dongd.search.pojo.entity.SearchHistory;

import java.util.List;

/**
 * <p>
 * 搜索历史表 服务类
 * </p>
 *
 * @author Ascence
 * @since 2026-02-01
 */
public interface ISearchHistoryService extends IService<SearchHistory> {

    /**
     * 添加搜索历史
     *
     * @param keyword 搜索关键词
     * @return 结果
     */
    Result<Void> addSearchHistory(String keyword);

    /**
     * 异步添加搜索历史，不阻塞搜索请求
     *
     * @param userId  用户ID
     * @param keyword 搜索关键词
     */
    void addSearchHistoryAsync(Long userId, String keyword);

    /**
     * 获取用户的搜索历史列表
     *
     * @return 搜索历史列表
     */
    Result<List<String>> getSearchHistoryList();

    /**
     * 清空用户的搜索历史
     *
     * @return 结果
     */
    Result<Void> clearSearchHistory();

    /**
     * 删除指定的搜索历史记录
     *
     * @param id 搜索历史ID
     * @return 结果
     */
    Result<Void> deleteSearchHistory(Long id);

    /**
     * 获取热门搜索关键词（根据搜索次数排序）
     *
     * @param limit 返回数量限制
     * @return 热门搜索关键词列表
     */
    Result<List<String>> getHotSearchList(Integer limit);
}
