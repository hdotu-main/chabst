package com.dongd.crm.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.dongd.common.pojo.dto.crm.StrategyCommentDto;
import com.dongd.common.util.Result;
import com.dongd.crm.pojo.entity.StrategyComment;
import com.dongd.crm.pojo.qo.StrategyCommentQo;
import com.dongd.crm.pojo.vo.StrategyCommentVo;

import java.util.List;

/**
 * <p>
 * 攻略评论表 服务类
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
public interface IStrategyCommentService extends IService<StrategyComment> {

    Result<Void> add(StrategyCommentDto strategyCommentDto);

    void delete(Long id);

    List<StrategyCommentVo> rollPageComments(StrategyCommentQo strategyCommentQo);
}
