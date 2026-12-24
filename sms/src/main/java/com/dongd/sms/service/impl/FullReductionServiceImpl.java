package com.dongd.sms.service.impl;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.dongd.common.pojo.dto.pms.ProductSmsDto;
import com.dongd.common.pojo.dto.sms.FullReductionDto;
import com.dongd.common.util.Result;
import com.dongd.sms.feign.PmsFeignService;
import com.dongd.sms.mapper.FullReductionMapper;
import com.dongd.sms.pojo.entity.FlashProductRelation;
import com.dongd.sms.pojo.entity.FullReduction;
import com.dongd.sms.pojo.entity.Ladder;
import com.dongd.sms.service.IFlashProductRelationService;
import com.dongd.sms.service.IFullReductionService;
import com.dongd.sms.service.ILadderService;
import io.seata.spring.annotation.GlobalTransactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

/**
 * <p>
 * 商品满减 服务实现类
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
@Service
@RequiredArgsConstructor
public class FullReductionServiceImpl extends ServiceImpl<FullReductionMapper, FullReduction> implements IFullReductionService {

    private final IFlashProductRelationService flashProductRelationService;
    private final ILadderService ladderService;
    private final PmsFeignService pmsFeignService;

    @Override
    @GlobalTransactional
    public Result<Void> saveBatchItem(List<FullReductionDto> fullReductionDTOS) {
        if (fullReductionDTOS == null || fullReductionDTOS.isEmpty()) {
            return Result.error("满减信息不能为空");
        }
        for (FullReductionDto dto : fullReductionDTOS) {
            if (dto.getProductId() == null || dto.getFullPrice() == null || dto.getReducePrice() == null
                    || dto.getFullPrice().compareTo(BigDecimal.ZERO) <= 0
                    || dto.getReducePrice().compareTo(BigDecimal.ZERO) < 0
                    || dto.getReducePrice().compareTo(dto.getFullPrice()) >= 0) {
                return Result.error("满减规则不合法");
            }
            dto.setId(null);
        }
        List<Long> productIds = fullReductionDTOS.stream().map(FullReductionDto::getProductId).distinct().toList();
        lambdaUpdate().in(FullReduction::getProductId, productIds).remove();
        saveBatch(BeanUtil.copyToList(fullReductionDTOS, FullReduction.class));
        flashProductRelationService.lambdaUpdate()
                .in(FlashProductRelation::getProductId, productIds)
                .remove();
        ladderService.lambdaUpdate()
                .in(Ladder::getProductId, productIds)
                .remove();

        List<ProductSmsDto> list = productIds.stream().map(id -> {
                    ProductSmsDto productSmsDto = new ProductSmsDto();
                    productSmsDto.setId(id);
                    productSmsDto.setPromotionType(3);
                    return productSmsDto;
                })
                .toList();
        pmsFeignService.updateBatch(list);

        return Result.success();
    }

    @Override
    @GlobalTransactional
    public Result<Void> removeBatchByProductId(List<Long> productIds) {
        if (productIds == null || productIds.isEmpty()) {
            return Result.success();
        }
        lambdaUpdate()
                .in(FullReduction::getProductId, productIds)
                .remove();

        List<ProductSmsDto> list = productIds.stream().map(id -> {
                    ProductSmsDto productSmsDto = new ProductSmsDto();
                    productSmsDto.setId(id);
                    productSmsDto.setPromotionType(0);
                    return productSmsDto;
                })
                .toList();
        pmsFeignService.updateBatch(list);

        return Result.success();
    }
}
