package com.dongd.crm.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.dongd.common.util.Result;
import com.dongd.common.util.UserHolder;
import com.dongd.crm.mapper.FavoriteStrategyMapper;
import com.dongd.crm.pojo.entity.FavoriteStrategy;
import com.dongd.crm.service.IFavoriteStrategyService;
import com.dongd.crm.service.InteractionCacheService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 收藏的博客 服务实现类
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FavoriteStrategyServiceImpl extends ServiceImpl<FavoriteStrategyMapper, FavoriteStrategy> implements IFavoriteStrategyService {

    private final InteractionCacheService interactionCacheService;

    @Override
    public Result<Void> favorite(Long strategyId) {
        Long userId = UserHolder.getUserId();
        if (strategyId == null || userId == null) {
            return Result.error("参数错误");
        }
        try {
            InteractionCacheService.StrategyMeta meta = interactionCacheService.resolveFavoriteStrategy(strategyId);
            if (meta == null) {
                return Result.error("攻略不存在");
            }
            // 收藏状态与兴趣权重在 Redis 中原子切换，收藏记录异步落库
            interactionCacheService.toggleFavoriteStrategy(userId, strategyId, meta.categoryId());
            return Result.success();
        } catch (Exception e) {
            log.error("收藏攻略失败: strategyId={}", strategyId, e);
            return Result.error("操作失败");
        }
    }
}
