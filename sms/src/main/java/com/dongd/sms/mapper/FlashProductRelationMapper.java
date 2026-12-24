package com.dongd.sms.mapper;

import com.dongd.common.pojo.dto.pms.ProductSmsDto;
import com.dongd.sms.pojo.entity.FlashProductRelation;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * <p>
 * 秒杀商品关联 Mapper 接口
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
public interface FlashProductRelationMapper extends BaseMapper<FlashProductRelation> {

    List<ProductSmsDto> listProductSmsDto(@Param("productIds") List<Long> productIds);
}
