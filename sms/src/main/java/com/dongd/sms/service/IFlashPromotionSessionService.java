package com.dongd.sms.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.dongd.common.util.Result;
import com.dongd.sms.pojo.entity.FlashPromotionSession;
import com.dongd.sms.pojo.vo.FlashPromotionSessionVo;

import java.util.List;

/**
 * <p>
 * 秒杀活动场次表 服务类
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
public interface IFlashPromotionSessionService extends IService<FlashPromotionSession> {

    List<FlashPromotionSessionVo> listDetailByPromotionId(Long promotionId);

    Result<Void> deleteById(Long id);
}
