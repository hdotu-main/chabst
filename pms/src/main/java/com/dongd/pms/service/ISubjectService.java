package com.dongd.pms.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.dongd.pms.pojo.entity.Subject;
import com.dongd.pms.pojo.qo.SubjectQo;
import com.dongd.common.pojo.dto.pms.SubjectDto;
import com.dongd.common.util.PageResult;
import com.dongd.common.util.Result;

import java.util.List;

/**
 * <p>
 * 专题 服务类
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
public interface ISubjectService extends IService<Subject> {

    PageResult<Subject> pageItem(SubjectQo subjectQo);

    Result<Void> deleteBatchByIds(List<Long> ids);

    Result<Void> add(SubjectDto subjectDto);

    Result<Void> modifyById(SubjectDto subjectDto);

    Result<Void> load(Long id);

    Subject getCurrentSubject();
}
