package com.dongd.crm.mapper;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.dongd.common.pojo.dto.crm.MessageDto;
import com.dongd.crm.pojo.entity.StrategyReply;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dongd.crm.pojo.vo.StrategyReplyVo;

import java.util.List;

/**
 * <p>
 * 攻略回复表 Mapper 接口
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
public interface StrategyReplyMapper extends BaseMapper<StrategyReply> {

    List<MessageDto> listMessageByIds(List<Long> ids);

    Page<StrategyReplyVo> pageReplies(Long commentId, IPage<StrategyReplyVo> iPage);
}
