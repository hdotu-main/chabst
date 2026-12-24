package com.dongd.pms.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.dongd.common.pojo.dto.crm.MessageDto;
import com.dongd.common.pojo.dto.pms.DiscussionDto;
import com.dongd.common.util.Result;
import com.dongd.pms.pojo.entity.Discussion;
import com.dongd.pms.pojo.vo.DiscussionVo;

import java.util.List;

/**
 * <p>
 * 商品讨论 服务类
 * </p>
 *
 * @author Ascence
 * @since 2026-01-21
 */
public interface IDiscussionService extends IService<Discussion> {

    List<DiscussionVo> pageItem(Long current, Long productId);

    List<DiscussionVo> pageReply(Long current, Long parentId);

    Result<Void> removeItem(Long id);

    Result<Void> add(DiscussionDto discussionDto);

    List<MessageDto> listMessageByIdsDiscussion(List<Long> ids);

    List<MessageDto> listMessageByIdsReply(List<Long> ids);
}
