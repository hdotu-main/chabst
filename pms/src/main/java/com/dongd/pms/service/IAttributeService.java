package com.dongd.pms.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.dongd.common.pojo.dto.pms.AttributeDto;
import com.dongd.common.util.PageResult;
import com.dongd.common.util.Result;
import com.dongd.pms.pojo.entity.Attribute;
import com.dongd.pms.pojo.qo.AttributeQo;
import com.dongd.pms.pojo.vo.AttributeVo;

import java.util.List;

/**
 * <p>
 * 商品属性 服务类
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
public interface IAttributeService extends IService<Attribute> {

    List<AttributeVo> listByCategoryId(Long categoryId);

    PageResult<Attribute> pageItem(AttributeQo attributeQo);

    Result<Void> deleteBatchByIds(List<Long> ids);

    Result<Void> add(AttributeDto attributeDto);

    Result<Void> mofidyById(AttributeDto attributeDto);
}
