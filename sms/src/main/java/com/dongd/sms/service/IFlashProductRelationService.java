package com.dongd.sms.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.dongd.common.pojo.dto.sms.FlashProductRelationDto;
import com.dongd.common.util.PageResult;
import com.dongd.common.util.Result;
import com.dongd.sms.pojo.entity.FlashProductRelation;
import com.dongd.sms.pojo.qo.FlashProductRelationQo;

import java.util.List;

/**
 * <p>
 * 秒杀商品关联 服务类
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
public interface IFlashProductRelationService extends IService<FlashProductRelation> {

    PageResult<FlashProductRelation> pageItem(FlashProductRelationQo flashProductRelationQo);

    Result<Void> saveBatchItem(List<FlashProductRelationDto> flashProductRelationDTOList);

    Result<Void> updateBatchItem(FlashProductRelationDto flashProductRelationDto);

    Result<Void> removeBatchItem(List<Long> ids);

    List<Long> pageProductIdsByPromotionAndSession(Long current, Long flashId, Long flashSessionId);

    Boolean judgeFlashStatus(Long productId, Long flashPromotionId, Long flashPromotionSessionId);
}
