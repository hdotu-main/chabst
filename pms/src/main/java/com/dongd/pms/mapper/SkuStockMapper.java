package com.dongd.pms.mapper;

import com.dongd.common.pojo.dto.pms.SkuProductDto;
import com.dongd.pms.pojo.entity.SkuStock;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;

/**
 * <p>
 * 商品sku库存 Mapper 接口
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
public interface SkuStockMapper extends BaseMapper<SkuStock> {

    /**
     * 一次联表查询获取 SKU 及所属商品的下单所需基础信息
     */
    SkuProductDto getSkuProductBySkuId(@Param("skuId") Long skuId);
}
