package com.dongd.pms.mapper;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.dongd.pms.pojo.entity.Attribute;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dongd.pms.pojo.qo.AttributeQo;
import com.dongd.pms.pojo.vo.AttributeVo;

import java.util.List;

/**
 * <p>
 * 商品属性 Mapper 接口
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
public interface AttributeMapper extends BaseMapper<Attribute> {

    List<AttributeVo> listByCategoryId(Long categoryId);

    Page<Attribute> pageItem(AttributeQo attributeQo, IPage<Attribute> iPage);
}
