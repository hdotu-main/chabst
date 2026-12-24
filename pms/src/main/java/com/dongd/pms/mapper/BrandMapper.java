package com.dongd.pms.mapper;

import com.dongd.pms.pojo.entity.Brand;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dongd.pms.pojo.vo.BrandVo;

import java.util.List;

/**
 * <p>
 * 品牌 Mapper 接口
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
public interface BrandMapper extends BaseMapper<Brand> {

    List<BrandVo> listByCategoryId(Long categoryId);
}
