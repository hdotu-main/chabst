package com.dongd.pms.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.dongd.common.pojo.dto.pms.AttributeDto;
import com.dongd.common.util.PageResult;
import com.dongd.common.util.QueryAccessor;
import com.dongd.common.util.Result;
import com.dongd.pms.mapper.AttributeMapper;
import com.dongd.pms.pojo.entity.Attribute;
import com.dongd.pms.pojo.entity.AttributeAttributeGroupRelation;
import com.dongd.pms.pojo.entity.CategoryAttributeRelation;
import com.dongd.pms.pojo.qo.AttributeQo;
import com.dongd.pms.pojo.vo.AttributeVo;
import com.dongd.pms.service.IAttributeAttributeGroupRelationService;
import com.dongd.pms.service.IAttributeService;
import com.dongd.pms.service.ICategoryAttributeRelationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * <p>
 * 商品属性 服务实现类
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
@Service
@RequiredArgsConstructor
public class AttributeServiceImpl extends ServiceImpl<AttributeMapper, Attribute> implements IAttributeService {

    private final IAttributeAttributeGroupRelationService attributeAttributeGroupRelationService;
    private final ICategoryAttributeRelationService categoryAttributeRelationService;

    @Override
    public List<AttributeVo> listByCategoryId(Long categoryId) {
        return baseMapper.listByCategoryId(categoryId);
    }

    @Override
    public PageResult<Attribute> pageItem(AttributeQo attributeQo) {
        QueryAccessor.access(attributeQo);
        IPage<Attribute> iPage = new Page<>(attributeQo.getCurrent(), attributeQo.getSize());
        Page<Attribute> page = baseMapper.pageItem(attributeQo, iPage);
        return new PageResult<>(page.getTotal(), page.getRecords());
    }

    @Override
    @Transactional
    public Result<Void> deleteBatchByIds(List<Long> ids) {
        attributeAttributeGroupRelationService.lambdaUpdate()
                .in(AttributeAttributeGroupRelation::getAttributeId, ids)
                .remove();
        categoryAttributeRelationService.lambdaUpdate()
                .in(CategoryAttributeRelation::getAttributeId, ids)
                .remove();
        return removeBatchByIds(ids) ? Result.success() : Result.error();
    }

    @Override
    @Transactional
    public Result<Void> add(AttributeDto attributeDto) {
        Attribute attribute = BeanUtil.copyProperties(attributeDto, Attribute.class);
        boolean result = save(attribute);
        if (!result) return Result.error();
        attributeAttributeGroupRelationService.saveBatch(
                attributeDto.getAttributeGroupIds()
                        .stream()
                        .map(attributeGroupId -> new AttributeAttributeGroupRelation(null, attribute.getId(), attributeGroupId))
                        .toList()
        );
        categoryAttributeRelationService.saveBatch(
                attributeDto.getCategoryIds()
                        .stream()
                        .map(categoryId -> new CategoryAttributeRelation(null, attribute.getId(), categoryId))
                        .toList()
        );

        return Result.success();
    }

    @Override
    @Transactional
    public Result<Void> mofidyById(AttributeDto attributeDto) {
        boolean result = updateById(BeanUtil.copyProperties(attributeDto, Attribute.class));
        if (!result) return Result.error();
        if (CollUtil.isNotEmpty(attributeDto.getAttributeGroupIds())) {
            attributeAttributeGroupRelationService.lambdaUpdate()
                    .eq(AttributeAttributeGroupRelation::getAttributeId, attributeDto.getId())
                    .remove();
            attributeAttributeGroupRelationService.saveBatch(
                    attributeDto.getAttributeGroupIds()
                            .stream()
                            .map(attributeGroupId -> new AttributeAttributeGroupRelation(null, attributeDto.getId(), attributeGroupId))
                            .toList()
            );
        }
        if (CollUtil.isNotEmpty(attributeDto.getCategoryIds())) {
            categoryAttributeRelationService.lambdaUpdate()
                    .eq(CategoryAttributeRelation::getAttributeId, attributeDto.getId())
                    .remove();
            categoryAttributeRelationService.saveBatch(
                    attributeDto.getCategoryIds()
                            .stream()
                            .map(categoryId -> new CategoryAttributeRelation(null, attributeDto.getId(), categoryId))
                            .toList()
            );
        }

        return Result.success();
    }
}
