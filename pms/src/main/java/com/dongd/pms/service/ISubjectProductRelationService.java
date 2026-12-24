package com.dongd.pms.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.dongd.pms.pojo.entity.SubjectProductRelation;
import com.dongd.common.pojo.dto.pms.SubjectProductRelationDto;
import com.dongd.common.util.Result;

import java.util.List;

/**
 * <p>
 * 专题商品关系 服务类
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
public interface ISubjectProductRelationService extends IService<SubjectProductRelation> {

    Result<Void> addBatch(List<SubjectProductRelationDto> subjectProductRelationDTOList);

    Result<Void> removeBatchByProductIds(List<Long> productIds);

    List<Long> listProductIdsBySubjectId(Long id);
}
