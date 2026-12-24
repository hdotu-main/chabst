package com.dongd.pms.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.dongd.pms.mapper.SubjectProductRelationMapper;
import com.dongd.pms.pojo.entity.Subject;
import com.dongd.pms.pojo.entity.SubjectProductRelation;
import com.dongd.pms.service.ISubjectProductRelationService;
import com.dongd.pms.service.ISubjectService;
import com.dongd.common.pojo.dto.pms.SubjectProductRelationDto;
import com.dongd.common.constant.RedisConstant;
import com.dongd.common.util.Result;
import cn.hutool.json.JSONUtil;
import org.springframework.data.redis.core.StringRedisTemplate;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * <p>
 * 专题商品关系 服务实现类
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
@Service
@RequiredArgsConstructor(onConstructor_ = @Lazy)
public class SubjectProductRelationServiceImpl extends ServiceImpl<SubjectProductRelationMapper, SubjectProductRelation> implements ISubjectProductRelationService {

    private final ISubjectService subjectService;
    private final StringRedisTemplate template;

    @Override
    @Transactional
    public Result<Void> addBatch(List<SubjectProductRelationDto> subjectProductRelationDTOList) {
        if (CollUtil.isEmpty(subjectProductRelationDTOList)) {
            return Result.error("专题商品关系不能为空");
        }
        List<Long> subjectIds = subjectProductRelationDTOList.stream()
                .map(SubjectProductRelationDto::getSubjectId)
                .distinct()
                .toList();
        List<Subject> subjectList = subjectService.listByIds(subjectIds);
        java.util.Set<Long> existIds = subjectList.stream().map(Subject::getId).collect(java.util.stream.Collectors.toSet());
        if (existIds.size() != subjectIds.size()) {
            return Result.error("专题不存在");
        }
        saveBatch(BeanUtil.copyToList(subjectProductRelationDTOList, SubjectProductRelation.class));
        refreshSubjectCount(subjectIds);
        return Result.success();
    }

    @Override
    @Transactional
    public Result<Void> removeBatchByProductIds(List<Long> productIds) {
        if (CollUtil.isEmpty(productIds)) {
            return Result.success();
        }
        List<Long> subjectIds = lambdaQuery()
                .in(SubjectProductRelation::getProductId, productIds)
                .list()
                .stream()
                .map(SubjectProductRelation::getSubjectId)
                .distinct()
                .toList();
        lambdaUpdate()
                .in(SubjectProductRelation::getProductId, productIds)
                .remove();
        refreshSubjectCount(subjectIds);
        return Result.success();
    }

    private void refreshSubjectCount(List<Long> subjectIds) {
        if (CollUtil.isEmpty(subjectIds)) {
            return;
        }
        Subject cached = null;
        String cachedJson = template.opsForValue().get(RedisConstant.SUBJECT);
        if (cachedJson != null && !cachedJson.isEmpty()) {
            cached = JSONUtil.toBean(cachedJson, Subject.class);
        }
        for (Long subjectId : subjectIds) {
            long count = lambdaQuery().eq(SubjectProductRelation::getSubjectId, subjectId).count();
            subjectService.lambdaUpdate()
                    .eq(Subject::getId, subjectId)
                    .set(Subject::getProductCount, (int) count)
                    .update();
            if (cached != null && subjectId.equals(cached.getId())) {
                cached.setProductCount((int) count);
                template.opsForValue().set(RedisConstant.SUBJECT, JSONUtil.toJsonStr(cached));
            }
        }
    }

    @Override
    public List<Long> listProductIdsBySubjectId(Long id) {
        return lambdaQuery()
                .eq(SubjectProductRelation::getSubjectId, id)
                .list()
                .stream()
                .map(SubjectProductRelation::getProductId)
                .toList();
    }
}
