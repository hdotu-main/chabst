package com.dongd.crm.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.dongd.common.util.Result;
import com.dongd.crm.pojo.entity.FavoriteStrategy;

/**
 * <p>
 * 收藏的博客 服务类
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
public interface IFavoriteStrategyService extends IService<FavoriteStrategy> {

    Result<Void> favorite(Long strategyId);
}
