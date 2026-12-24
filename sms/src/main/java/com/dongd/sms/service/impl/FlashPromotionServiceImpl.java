package com.dongd.sms.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.dongd.common.util.PageResult;
import com.dongd.common.util.QueryAccessor;
import com.dongd.common.util.Result;
import com.dongd.sms.mapper.FlashPromotionMapper;
import com.dongd.sms.pojo.entity.FlashProductRelation;
import com.dongd.sms.pojo.entity.FlashPromotion;
import com.dongd.sms.pojo.qo.FlashPromotionQo;
import com.dongd.sms.service.IFlashProductRelationService;
import com.dongd.sms.service.IFlashPromotionService;
import com.dongd.sms.feign.PmsFeignService;
import com.dongd.common.pojo.dto.pms.ProductSmsDto;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

/**
 * <p>
 * 秒杀活动表 服务实现类
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
@Service
@RequiredArgsConstructor
public class FlashPromotionServiceImpl extends ServiceImpl<FlashPromotionMapper, FlashPromotion> implements IFlashPromotionService {

    private final IFlashProductRelationService flashProductRelationService;
    private final PmsFeignService pmsFeignService;

    @Override
    public PageResult<FlashPromotion> pageItem(FlashPromotionQo flashPromotionQo) {
        QueryAccessor.access(flashPromotionQo);
        Page<FlashPromotion> page = lambdaQuery()
                .like(flashPromotionQo.getTitle() != null, FlashPromotion::getTitle, flashPromotionQo.getTitle())
                .last(flashPromotionQo.getLast())
                .page(new Page<>(flashPromotionQo.getCurrent(), flashPromotionQo.getSize()));

        return new PageResult<>(page.getTotal(), page.getRecords());
    }

    @Override
    @Transactional
    public Result<Void> deleteBatchByIds(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return Result.success();
        }
        List<Long> productIds = flashProductRelationService.lambdaQuery()
                .in(FlashProductRelation::getFlashPromotionId, ids)
                .list()
                .stream()
                .map(FlashProductRelation::getProductId)
                .distinct()
                .toList();
        flashProductRelationService.lambdaUpdate()
                .in(FlashProductRelation::getFlashPromotionId, ids)
                .remove();
        removeBatchByIds(ids);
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

    @Override
    public FlashPromotion getCurrentFlash() {
        LocalDate today = LocalDate.now();
        return lambdaQuery()
                .eq(FlashPromotion::getStatus, (byte) 1)
                .le(FlashPromotion::getStartDate, today)
                .ge(FlashPromotion::getEndDate, today)
                .orderByAsc(FlashPromotion::getStartDate)
                .last("limit 1")
                .one();
    }
}
