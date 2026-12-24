package com.dongd.pms.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.dongd.common.pojo.dto.crm.MessageDto;
import com.dongd.common.pojo.dto.pms.ProductReplyDto;
import com.dongd.common.pojo.qo.BaseRollQo;
import com.dongd.common.util.PageResult;
import com.dongd.common.util.Result;
import com.dongd.pms.pojo.entity.ProductReply;
import com.dongd.pms.pojo.qo.ProductReplyQo;

import java.util.List;

/**
 * <p>
 * 商品评价回复 服务类
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
public interface IProductReplyService extends IService<ProductReply> {

    PageResult<ProductReply> pageItem(ProductReplyQo productReplyQo);

    List<ProductReply> rollPageItem(BaseRollQo baseRollQo, Long productCommentId);

    Result<Void> add(ProductReplyDto productReplyDto);

    Result<Void> removeItem(Long id);

    List<MessageDto> listMessageByIds(List<Long> ids);
}
