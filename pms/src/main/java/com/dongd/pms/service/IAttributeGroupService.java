package com.dongd.pms.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.dongd.common.pojo.dto.pms.AttributeGroupDto;
import com.dongd.common.pojo.qo.BaseQo;
import com.dongd.common.util.PageResult;
import com.dongd.common.util.Result;
import com.dongd.pms.pojo.entity.AttributeGroup;
import com.dongd.pms.pojo.vo.AttributeGroupVo;

import java.util.List;

/**
 * <p>
 * 属性分组 服务类
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
public interface IAttributeGroupService extends IService<AttributeGroup> {

    List<AttributeGroupVo> listWithAttribute();

    PageResult<AttributeGroup> pageItem(BaseQo baseQo);

    Result<Void> deleteBatchByIds(List<Long> ids);

    Result<Void> add(AttributeGroupDto attributeGroupDto);

    Result<Void> modifyById(AttributeGroupDto attributeGroupDto);
}
