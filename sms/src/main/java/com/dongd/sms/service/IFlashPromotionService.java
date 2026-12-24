package com.dongd.sms.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.dongd.common.util.PageResult;
import com.dongd.common.util.Result;
import com.dongd.sms.pojo.entity.FlashPromotion;
import com.dongd.sms.pojo.qo.FlashPromotionQo;

import java.util.List;

/**
 * <p>
 * 秒杀活动表 服务类
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
public interface IFlashPromotionService extends IService<FlashPromotion> {

    PageResult<FlashPromotion> pageItem(FlashPromotionQo flashPromotionQo);

    Result<Void> deleteBatchByIds(List<Long> ids);

    FlashPromotion getCurrentFlash();
}
