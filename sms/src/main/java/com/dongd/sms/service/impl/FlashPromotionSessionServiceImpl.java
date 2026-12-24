package com.dongd.sms.service.impl;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.dongd.common.util.Result;
import com.dongd.sms.mapper.FlashPromotionSessionMapper;
import com.dongd.sms.pojo.entity.FlashProductRelation;
import com.dongd.sms.pojo.entity.FlashPromotionSession;
import com.dongd.sms.pojo.vo.FlashPromotionSessionVo;
import com.dongd.sms.service.IFlashProductRelationService;
import com.dongd.sms.service.IFlashPromotionSessionService;
import com.dongd.sms.feign.PmsFeignService;
import com.dongd.common.pojo.dto.pms.ProductSmsDto;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * <p>
 * 秒杀活动场次表 服务实现类
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
@Service
@RequiredArgsConstructor
public class FlashPromotionSessionServiceImpl extends ServiceImpl<FlashPromotionSessionMapper, FlashPromotionSession> implements IFlashPromotionSessionService {

    private final IFlashProductRelationService flashProductRelationService;
    private final PmsFeignService pmsFeignService;

    @Override
    public List<FlashPromotionSessionVo> listDetailByPromotionId(Long promotionId) {
        List<FlashProductRelation> flashProductRelationList = flashProductRelationService.lambdaQuery()
                .eq(FlashProductRelation::getFlashPromotionId, promotionId)
                .list();
        List<Long> ids = flashProductRelationList.stream().map(FlashProductRelation::getFlashPromotionSessionId).distinct().toList();
        if (ids.isEmpty()) {
            return List.of();
        }
        List<FlashPromotionSession> flashPromotionSessionList = listByIds(ids);
        List<FlashPromotionSessionVo> flashPromotionSessionVOList = BeanUtil.copyToList(flashPromotionSessionList, FlashPromotionSessionVo.class);

        flashPromotionSessionVOList.forEach(flashPromotionSessionVo -> flashProductRelationList.forEach(flashProductRelation -> {
            if (flashProductRelation.getFlashPromotionSessionId().equals(flashPromotionSessionVo.getId())) {
                flashPromotionSessionVo.setProductLimit(flashPromotionSessionVo.getProductLimit() == null ? 0 : flashPromotionSessionVo.getProductLimit() + flashProductRelation.getFlashPromotionLimit());
            }
        }));

        return flashPromotionSessionVOList;
    }

    @Override
    @Transactional
    public Result<Void> deleteById(Long id) {
        List<Long> productIds = flashProductRelationService.lambdaQuery()
                .eq(FlashProductRelation::getFlashPromotionSessionId, id)
                .list()
                .stream()
                .map(FlashProductRelation::getProductId)
                .distinct()
                .toList();
        removeById(id);
        flashProductRelationService.lambdaUpdate()
                .eq(FlashProductRelation::getFlashPromotionSessionId, id)
                .remove();
        List<ProductSmsDto> resetList = productIds.stream()
                .filter(productId -> !flashProductRelationService.lambdaQuery()
                        .eq(FlashProductRelation::getProductId, productId).exists())
                .map(productId -> {
                    ProductSmsDto dto = new ProductSmsDto();
                    dto.setId(productId);
                    dto.setPromotionType(0);
                    return dto;
                })
                .toList();
        if (!resetList.isEmpty()) {
            pmsFeignService.updateBatch(resetList);
        }
        return Result.success();
    }
}
