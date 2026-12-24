package com.dongd.crm.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.dongd.common.util.Result;
import com.dongd.common.util.UserHolder;
import com.dongd.crm.pojo.entity.FavoriteProduct;
import com.dongd.crm.mapper.FavoriteProductMapper;
import com.dongd.crm.service.IFavoriteProductService;
import com.dongd.crm.service.InteractionCacheService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * <p>
 *  服务实现类
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FavoriteProductServiceImpl extends ServiceImpl<FavoriteProductMapper, FavoriteProduct> implements IFavoriteProductService {

    private final InteractionCacheService interactionCacheService;

    @Override
    public Result<Void> add(Long id) {
        Long userId = UserHolder.getUserId();
        if (id == null || userId == null) {
            return Result.error("参数错误");
        }
        try {
            // 收藏状态在 Redis 中原子切换，收藏记录异步落库
            interactionCacheService.toggleFavoriteProduct(userId, id);
            return Result.success();
        } catch (Exception e) {
            log.error("收藏商品失败: productId={}", id, e);
            return Result.error("操作失败");
        }
    }

    @Override
    public List<Long> listFavoriteProductIds() {
        return interactionCacheService.listFavoriteProductIds(UserHolder.getUserId());
    }
}
