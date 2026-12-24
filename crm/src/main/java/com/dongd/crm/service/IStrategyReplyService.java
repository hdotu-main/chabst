package com.dongd.crm.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.dongd.common.pojo.dto.crm.StrategyReplyDto;
import com.dongd.common.util.PageResult;
import com.dongd.common.util.Result;
import com.dongd.crm.pojo.entity.StrategyReply;
import com.dongd.crm.pojo.vo.StrategyReplyVo;

/**
 * <p>
 * 攻略回复表 服务类
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
public interface IStrategyReplyService extends IService<StrategyReply> {

    Result<Void> add(StrategyReplyDto strategyReplyDto);

    Result<Void> delete(Long id);

    PageResult<StrategyReplyVo> pageReply(Long commentId, Long current);
}
