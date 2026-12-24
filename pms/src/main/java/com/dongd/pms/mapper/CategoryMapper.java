package com.dongd.pms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;
import com.dongd.common.pojo.dto.pms.CategoryBasicDto;
import com.dongd.pms.pojo.entity.Category;

import java.util.List;

/**
 * <p>
 * 商品分类 Mapper 接口
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
public interface CategoryMapper extends BaseMapper<Category> {

    List<CategoryBasicDto> listByProductIds(@Param("productIds") List<Long> productIds);
}
