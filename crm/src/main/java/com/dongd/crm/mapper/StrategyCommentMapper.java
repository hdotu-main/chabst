package com.dongd.crm.mapper;

import com.dongd.common.pojo.dto.crm.MessageDto;
import com.dongd.crm.pojo.entity.StrategyComment;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dongd.crm.pojo.qo.StrategyCommentQo;
import com.dongd.crm.pojo.vo.StrategyCommentVo;

import java.util.List;

/**
 * <p>
 * 攻略评论表 Mapper 接口
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
public interface StrategyCommentMapper extends BaseMapper<StrategyComment> {

    List<StrategyCommentVo> rollPageComments(StrategyCommentQo strategyCommentQo);

    List<MessageDto> listMessageByIds(List<Long> ids);
}
