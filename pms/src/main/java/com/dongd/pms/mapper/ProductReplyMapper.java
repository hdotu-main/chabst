package com.dongd.pms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;
import com.dongd.common.pojo.dto.crm.MessageDto;
import com.dongd.pms.pojo.entity.ProductReply;

import java.util.List;

/**
 * <p>
 * 商品评价回复 Mapper 接口
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
public interface ProductReplyMapper extends BaseMapper<ProductReply> {

    List<MessageDto> listMessageByIds(@Param("ids") List<Long> ids);
}
