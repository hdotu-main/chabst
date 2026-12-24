package com.dongd.pms.service.impl;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.dongd.common.pojo.dto.pms.AttributeGroupDto;
import com.dongd.common.pojo.qo.BaseQo;
import com.dongd.common.util.PageResult;
import com.dongd.common.util.QueryAccessor;
import com.dongd.common.util.Result;
import com.dongd.pms.mapper.AttributeGroupMapper;
import com.dongd.pms.pojo.entity.AttributeAttributeGroupRelation;
import com.dongd.pms.pojo.entity.AttributeGroup;
import com.dongd.pms.pojo.vo.AttributeGroupVo;
import com.dongd.pms.service.IAttributeAttributeGroupRelationService;
import com.dongd.pms.service.IAttributeGroupService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * <p>
 * 属性分组 服务实现类
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
@Service
@RequiredArgsConstructor
public class AttributeGroupServiceImpl extends ServiceImpl<AttributeGroupMapper, AttributeGroup> implements IAttributeGroupService {

    private final IAttributeAttributeGroupRelationService attributeAttributeGroupRelationService;

    @Override
    public List<AttributeGroupVo> listWithAttribute() {
        return baseMapper.listWithAttribute();
    }

    @Override
    public PageResult<AttributeGroup> pageItem(BaseQo baseQo) {
        QueryAccessor.access(baseQo);
        Page<AttributeGroup> page = lambdaQuery()
                .last(baseQo.getLast())
                .page(new Page<>(baseQo.getCurrent(), baseQo.getSize()));

        return new PageResult<>(page.getTotal(), page.getRecords());
    }

    @Override
    @Transactional
    public Result<Void> deleteBatchByIds(List<Long> ids) {
        removeBatchByIds(ids);
        attributeAttributeGroupRelationService.lambdaUpdate()
                .in(AttributeAttributeGroupRelation::getAttributeGroupId, ids)
                .remove();
        return Result.success();
    }

    @Override
    public Result<Void> add(AttributeGroupDto attributeGroupDto) {
        try {
            boolean result = save(BeanUtil.copyProperties(attributeGroupDto, AttributeGroup.class));
            if (!result) return Result.error();
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }

        return Result.success();
    }

    @Override
    public Result<Void> modifyById(AttributeGroupDto attributeGroupDto) {
        try {
            boolean result = updateById(BeanUtil.copyProperties(attributeGroupDto, AttributeGroup.class));
            if (!result) return Result.error();
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }

        return Result.success();
    }
}
