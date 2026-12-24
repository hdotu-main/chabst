package com.dongd.pms.service;

import com.dongd.pms.pojo.entity.SkuStock;
import com.baomidou.mybatisplus.extension.service.IService;
import com.dongd.common.pojo.dto.pms.SkuProductDto;

import java.util.List;

/**
 * <p>
 * 商品sku库存 服务类
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
public interface ISkuStockService extends IService<SkuStock> {

    Boolean judgeStock(List<Long> skuIds, List<Integer> quantities);

    void updateStock(List<Long> skuIds, List<Integer> quantities, Integer action);

    /**
     * 根据商品ID查询SKU库存列表（带缓存）
     */
    List<SkuStock> listByProductId(Long productId);

    /**
     * 根据SKU ID联表查询SKU与商品的基础信息
     */
    SkuProductDto getSkuProductBySkuId(Long skuId);
}
