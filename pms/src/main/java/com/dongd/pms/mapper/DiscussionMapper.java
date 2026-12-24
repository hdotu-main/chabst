package com.dongd.pms.mapper;

import com.dongd.common.pojo.dto.crm.MessageDto;
import com.dongd.pms.pojo.entity.Discussion;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * <p>
 * 商品讨论 Mapper 接口
 * </p>
 *
 * @author Ascence
 * @since 2026-01-21
 */
public interface DiscussionMapper extends BaseMapper<Discussion> {

    List<MessageDto> listMessageByIdsDiscussion(@Param("ids") List<Long> ids);

    List<MessageDto> listMessageByIdsReply(@Param("ids") List<Long> ids);
}
