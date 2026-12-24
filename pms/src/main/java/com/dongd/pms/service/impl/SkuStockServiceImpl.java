package com.dongd.pms.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.dongd.common.pojo.dto.pms.SkuProductDto;
import com.dongd.pms.mapper.SkuStockMapper;
import com.dongd.pms.pojo.entity.SkuStock;
import com.dongd.pms.service.ISkuStockService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * <p>
 * 商品sku库存 服务实现类
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
@Service
public class SkuStockServiceImpl extends ServiceImpl<SkuStockMapper, SkuStock> implements ISkuStockService {

    @Override
    public Boolean judgeStock(List<Long> skuIds, List<Integer> quantities) {
        List<SkuStock> skuStockList = lambdaQuery()
                .in(SkuStock::getId, skuIds)
                .list();
        // 创建Map以快速查找，提升性能
        java.util.Map<Long, SkuStock> skuStockMap = skuStockList.stream()
                .collect(java.util.stream.Collectors.toMap(SkuStock::getId, s -> s));

        // 先按SKU ID聚合数量（处理购物车中同一商品多行的情况）
        java.util.Map<Long, Integer> skuQuantityMap = new java.util.HashMap<>();
        for (int i = 0; i < skuIds.size(); i++) {
            skuQuantityMap.merge(skuIds.get(i), quantities.get(i), Integer::sum);
        }

        // 检查每个SKU的聚合数量是否超过库存
        for (java.util.Map.Entry<Long, Integer> entry : skuQuantityMap.entrySet()) {
            SkuStock skuStock = skuStockMap.get(entry.getKey());
            if (skuStock == null || skuStock.getStock() < entry.getValue()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public List<SkuStock> listByProductId(Long productId) {
        return lambdaQuery()
                .eq(SkuStock::getProductId, productId)
                .list();
    }

    @Override
    public SkuProductDto getSkuProductBySkuId(Long skuId) {
        if (skuId == null) {
            return null;
        }
        return baseMapper.getSkuProductBySkuId(skuId);
    }

    @Override
    @Transactional
    public void updateStock(List<Long> skuIds, List<Integer> quantities, Integer action) {
        if (skuIds == null || quantities == null || skuIds.size() != quantities.size()) {
            throw new RuntimeException("库存参数不匹配");
        }
        if (action == null || (action != 0 && action != 1)) {
            throw new RuntimeException("库存操作类型错误");
        }
        for (int i = 0; i < skuIds.size(); i++) {
            Long skuId = skuIds.get(i);
            Integer quantity = quantities.get(i);
            if (quantity == null || quantity <= 0) {
                throw new RuntimeException("库存数量必须大于0");
            }
            if (action == 0) {
                // 扣减库存：原子更新并确保库存充足，防止超卖
                boolean updated = lambdaUpdate()
                        .eq(SkuStock::getId, skuId)
                        .ge(SkuStock::getStock, quantity)
                        .setSql("stock = stock - " + quantity)
                        .update();
                if (!updated) {
                    throw new RuntimeException("SKU库存不足: " + skuId);
                }
            } else {
                // 恢复库存
                lambdaUpdate()
                        .eq(SkuStock::getId, skuId)
                        .setSql("stock = stock + " + quantity)
                        .update();
            }
        }
    }
}