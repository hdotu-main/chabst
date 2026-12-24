package com.dongd.pms.mapper;

import com.dongd.pms.pojo.entity.AttributeGroup;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dongd.pms.pojo.vo.AttributeGroupVo;

import java.util.List;

/**
 * <p>
 * 属性分组 Mapper 接口
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
public interface AttributeGroupMapper extends BaseMapper<AttributeGroup> {

    List<AttributeGroupVo> listWithAttribute();
}
