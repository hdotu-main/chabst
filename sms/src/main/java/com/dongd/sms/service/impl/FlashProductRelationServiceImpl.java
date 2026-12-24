package com.dongd.sms.service.impl;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.dongd.common.pojo.dto.pms.ProductSmsDto;
import com.dongd.common.pojo.dto.sms.FlashProductRelationDto;
import com.dongd.common.util.PageResult;
import com.dongd.common.util.QueryAccessor;
import com.dongd.common.util.Result;
import com.dongd.sms.feign.PmsFeignService;
import com.dongd.sms.mapper.FlashProductRelationMapper;
import com.dongd.sms.pojo.entity.*;
import com.dongd.sms.pojo.qo.FlashProductRelationQo;
import com.dongd.sms.service.*;
import io.seata.spring.annotation.GlobalTransactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/**
 * <p>
 * 秒杀商品关联 服务实现类
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
@Service
@RequiredArgsConstructor(onConstructor_ = @Lazy)
@Slf4j
public class FlashProductRelationServiceImpl extends ServiceImpl<FlashProductRelationMapper, FlashProductRelation> implements IFlashProductRelationService {

    private final IFullReductionService fullReductionService;
    private final ILadderService ladderService;
    private final PmsFeignService pmsFeignService;
    private final IFlashPromotionService flashPromotionService;
    private final IFlashPromotionSessionService flashPromotionSessionService;

    @Override
    public PageResult<FlashProductRelation> pageItem(FlashProductRelationQo flashProductRelationQo) {
        QueryAccessor.access(flashProductRelationQo);
        Page<FlashProductRelation> page = lambdaQuery()
                .eq(flashProductRelationQo.getFlashPromotionId() != null, FlashProductRelation::getFlashPromotionId, flashProductRelationQo.getFlashPromotionId())
                .eq(flashProductRelationQo.getFlashPromotionSessionId() != null, FlashProductRelation::getFlashPromotionSessionId, flashProductRelationQo.getFlashPromotionSessionId())
                .last(flashProductRelationQo.getLast())
                .page(new Page<>(flashProductRelationQo.getCurrent(), flashProductRelationQo.getSize()));

        return new PageResult<>(page.getTotal(), page.getRecords());
    }

    @Override
    @GlobalTransactional
    public Result<Void> saveBatchItem(List<FlashProductRelationDto> flashProductRelationDTOList) {
        if (flashProductRelationDTOList == null || flashProductRelationDTOList.isEmpty()) {
            return Result.error("秒杀商品不能为空");
        }
        for (FlashProductRelationDto dto : flashProductRelationDTOList) {
            if (dto.getProductId() == null || dto.getFlashPromotionId() == null || dto.getFlashPromotionSessionId() == null) {
                return Result.error("秒杀商品参数不完整");
            }
            dto.setId(null);
        }
        List<Long> productIds = flashProductRelationDTOList
                .stream()
                .map(FlashProductRelationDto::getProductId)
                .distinct()
                .toList();
        lambdaUpdate().in(FlashProductRelation::getProductId, productIds).remove();
        saveBatch(BeanUtil.copyToList(flashProductRelationDTOList, FlashProductRelation.class));
        fullReductionService.lambdaUpdate()
                .in(FullReduction::getProductId, productIds)
                .remove();
        ladderService.lambdaUpdate()
                .in(Ladder::getProductId, productIds)
                .remove();
        List<ProductSmsDto> productSmsDTOList = baseMapper.listProductSmsDto(productIds);
        if (!productSmsDTOList.isEmpty()) {
            pmsFeignService.updateBatch(productSmsDTOList);
        }

        return Result.success();
    }

    @Override
    @GlobalTransactional
    public Result<Void> updateBatchItem(FlashProductRelationDto flashProductRelationDto) {
        FlashProductRelation existing = flashProductRelationDto.getId() != null
                ? getById(flashProductRelationDto.getId()) : null;
        if (existing == null) {
            return Result.error("秒杀商品关联不存在");
        }
        Long productId = flashProductRelationDto.getProductId() != null
                ? flashProductRelationDto.getProductId() : existing.getProductId();
        updateById(BeanUtil.copyProperties(flashProductRelationDto, FlashProductRelation.class));
        List<ProductSmsDto> productSmsDTOList = baseMapper.listProductSmsDto(List.of(productId));
        if (!productSmsDTOList.isEmpty()) {
            pmsFeignService.updateBatch(productSmsDTOList);
        }

        return Result.success();
    }

    @Override
    @GlobalTransactional
    public Result<Void> removeBatchItem(List<Long> ids) {
        List<Long> productIds = listByIds(ids).stream().map(FlashProductRelation::getProductId).distinct().toList();
        removeBatchByIds(ids);
        List<Long> stillInFlash = productIds.stream()
                .filter(productId -> lambdaQuery().eq(FlashProductRelation::getProductId, productId).exists())
                .toList();
        List<ProductSmsDto> list = productIds.stream()
                .filter(productId -> !stillInFlash.contains(productId))
                .map(id -> {
                    ProductSmsDto productSmsDto = new ProductSmsDto();
                    productSmsDto.setId(id);
                    productSmsDto.setPromotionType(0);
                    return productSmsDto;
                })
                .toList();
        if (!list.isEmpty()) {
            pmsFeignService.updateBatch(list);
        }

        return Result.success();
    }

    @Override
    public List<Long> pageProductIdsByPromotionAndSession(Long current, Long flashId, Long flashSessionId) {
        long pageNo = current == null || current < 1 ? 1 : current;
        return lambdaQuery()
                .eq(flashId != null, FlashProductRelation::getFlashPromotionId, flashId)
                .eq(flashSessionId != null, FlashProductRelation::getFlashPromotionSessionId, flashSessionId)
                .orderByAsc(FlashProductRelation::getId)
                .page(new Page<>(pageNo, 15))
                .getRecords()
                .stream()
                .map(FlashProductRelation::getProductId)
                .toList();
    }

    @Override
    public Boolean judgeFlashStatus(Long productId, Long flashPromotionId, Long flashPromotionSessionId) {
        try {
            List<FlashProductRelation> relations = lambdaQuery()
                    .eq(FlashProductRelation::getProductId, productId)
                    .eq(FlashProductRelation::getFlashPromotionId, flashPromotionId)
                    .eq(FlashProductRelation::getFlashPromotionSessionId, flashPromotionSessionId)
                    .list();
            FlashProductRelation flashProductRelation = relations.isEmpty() ? null : relations.get(0);
            if (flashProductRelation == null) {
                log.warn("秒杀商品关联不存在，productId: {}", productId);
                return false;
            }

            FlashPromotion flashPromotion = flashPromotionService
                    .getById(flashProductRelation.getFlashPromotionId());
            if (flashPromotion == null) {
                log.warn("秒杀活动不存在，flashPromotionId: {}", flashProductRelation.getFlashPromotionId());
                return false;
            }
            if (flashPromotion.getStatus() != 1) {
                log.debug("秒杀活动未启用，flashPromotionId: {}", flashProductRelation.getFlashPromotionId());
                return false;
            }

            // 检查活动日期是否有效
            LocalDate today = LocalDate.now();
            if (flashPromotion.getStartDate() == null || flashPromotion.getEndDate() == null) {
                log.warn("秒杀活动日期为空，flashPromotionId: {}", flashPromotion.getId());
                return false;
            }
            if (flashPromotion.getStartDate().isAfter(today) || flashPromotion.getEndDate().isBefore(today)) {
                log.debug("不在秒杀活动日期内，productId: {}", productId);
                return false;
            }

            FlashPromotionSession flashPromotionSession = flashPromotionSessionService
                    .getById(flashProductRelation.getFlashPromotionSessionId());
            if (flashPromotionSession == null) {
                log.warn("秒杀场次不存在，flashSessionId: {}", flashProductRelation.getFlashPromotionSessionId());
                return false;
            }
            if (flashPromotionSession.getStatus() != 1) {
                log.debug("秒杀场次未启用，flashSessionId: {}", flashProductRelation.getFlashPromotionSessionId());
                return false;
            }

            // 检查场次时间是否有效
            if (flashPromotionSession.getStartTime() == null || flashPromotionSession.getEndTime() == null) {
                log.warn("秒杀场次时间为空，flashSessionId: {}", flashPromotionSession.getId());
                return false;
            }

            LocalTime now = LocalTime.now();
            LocalTime sessionStart = flashPromotionSession.getStartTime().toLocalTime();
            LocalTime sessionEnd = flashPromotionSession.getEndTime().toLocalTime();

            // 当前时间需要在场次时间段内（支持跨午夜场次）
            boolean isActive;
            if (!sessionStart.isAfter(sessionEnd)) {
                isActive = !now.isBefore(sessionStart) && !now.isAfter(sessionEnd);
            } else {
                isActive = !now.isBefore(sessionStart) || !now.isAfter(sessionEnd);
            }
            log.debug("秒杀状态判断，productId: {}, status: {}", productId, isActive);
            return isActive;
        } catch (Exception e) {
            log.error("判断秒杀状态异常，productId: {}", productId, e);
            return false;
        }
    }
}
