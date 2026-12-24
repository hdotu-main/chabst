package com.dongd.pms.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.dongd.pms.mapper.SubjectMapper;
import com.dongd.pms.pojo.entity.Subject;
import com.dongd.pms.pojo.entity.SubjectProductRelation;
import com.dongd.pms.pojo.qo.SubjectQo;
import com.dongd.pms.service.ISubjectProductRelationService;
import com.dongd.pms.service.ISubjectService;
import com.dongd.common.constant.RedisConstant;
import com.dongd.common.pojo.dto.pms.SubjectDto;
import com.dongd.common.util.PageResult;
import com.dongd.common.util.QueryAccessor;
import com.dongd.common.util.Result;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * <p>
 * 专题 服务实现类
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
@Service
@RequiredArgsConstructor
public class SubjectServiceImpl extends ServiceImpl<SubjectMapper, Subject> implements ISubjectService {

    private final ISubjectProductRelationService subjectProductRelationService;
    private final StringRedisTemplate template;

    @Override
    public PageResult<Subject> pageItem(SubjectQo subjectQo) {
        QueryAccessor.access(subjectQo);
        Page<Subject> page = lambdaQuery()
                .like(subjectQo.getTitle() != null, Subject::getTitle, subjectQo.getTitle())
                .last(subjectQo.getLast())
                .page(new Page<>(subjectQo.getCurrent(), subjectQo.getSize()));

        return new PageResult<>(page.getTotal(), page.getRecords());
    }

    @Override
    @Transactional
    public Result<Void> deleteBatchByIds(List<Long> ids) {
        removeBatchByIds(ids);
        subjectProductRelationService.lambdaUpdate()
                .in(SubjectProductRelation::getSubjectId, ids)
                .remove();
        refreshCacheIfNeeded(null, ids);
        return Result.success();
    }

    @Override
    public Result<Void> add(SubjectDto subjectDto) {
        Subject subject = BeanUtil.copyProperties(subjectDto, Subject.class);
        save(subject);
        return Result.success();
    }

    @Override
    public Result<Void> modifyById(SubjectDto subjectDto) {
        Subject existing = subjectDto.getId() != null ? getById(subjectDto.getId()) : null;
        if (existing == null) {
            return Result.error("专题不存在");
        }
        Subject subject = BeanUtil.copyProperties(subjectDto, Subject.class);
        boolean updated = updateById(subject);
        if (!updated) {
            return Result.error();
        }
        refreshCacheIfNeeded(subject.getId(), null);
        return Result.success();
    }

    private void refreshCacheIfNeeded(Long updatedId, List<Long> deletedIds) {
        String result = template.opsForValue().get(RedisConstant.SUBJECT);
        if (StrUtil.isEmpty(result)) {
            return;
        }
        Subject bean = JSONUtil.toBean(result, Subject.class);
        if (bean == null || bean.getId() == null) {
            template.delete(RedisConstant.SUBJECT);
            return;
        }
        if (deletedIds != null && deletedIds.contains(bean.getId())) {
            template.delete(RedisConstant.SUBJECT);
            return;
        }
        if (bean.getId().equals(updatedId)) {
            Subject latest = getById(updatedId);
            if (latest != null) {
                template.opsForValue().set(RedisConstant.SUBJECT, JSONUtil.toJsonStr(latest));
            } else {
                template.delete(RedisConstant.SUBJECT);
            }
        }
    }

    @Override
    public Result<Void> load(Long id) {
        Subject subject = id != null ? getById(id) : null;
        if (subject == null) {
            template.delete(RedisConstant.SUBJECT);
            return Result.error("专题不存在");
        }
        String result = template.opsForValue().get(RedisConstant.SUBJECT);
        if (StrUtil.isEmpty(result)) {
            template.opsForValue().set(RedisConstant.SUBJECT, JSONUtil.toJsonStr(subject));
            return Result.success();
        }
        Subject bean = JSONUtil.toBean(result, Subject.class);
        if (bean != null && id.equals(bean.getId())) {
            template.delete(RedisConstant.SUBJECT);
        } else {
            template.opsForValue().set(RedisConstant.SUBJECT, JSONUtil.toJsonStr(subject));
        }
        return Result.success();
    }

    @Override
    public Subject getCurrentSubject() {
        String result = template.opsForValue().get(RedisConstant.SUBJECT);
        if (StrUtil.isEmpty(result))
            return null;
        return JSONUtil.toBean(result, Subject.class);
    }
}
