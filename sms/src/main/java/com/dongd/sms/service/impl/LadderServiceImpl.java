package com.dongd.sms.service.impl;

import cn.hutool.core.bean.BeanUtil;
import com.dongd.common.pojo.dto.pms.ProductSmsDto;
import com.dongd.common.pojo.dto.sms.LadderDto;
import com.dongd.common.util.Result;
import com.dongd.sms.feign.PmsFeignService;
import com.dongd.sms.pojo.entity.FlashProductRelation;
import com.dongd.sms.pojo.entity.FullReduction;
import com.dongd.sms.pojo.entity.Ladder;
import com.dongd.sms.mapper.LadderMapper;
import com.dongd.sms.service.IFlashProductRelationService;
import com.dongd.sms.service.IFullReductionService;
import com.dongd.sms.service.ILadderService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import io.seata.spring.annotation.GlobalTransactional;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

/**
 * <p>
 * 商品阶梯价格 服务实现类
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
@Service
@RequiredArgsConstructor(onConstructor_ = @Lazy)
public class LadderServiceImpl extends ServiceImpl<LadderMapper, Ladder> implements ILadderService {

    private final IFlashProductRelationService flashProductRelationService;
    private final IFullReductionService fullReductionService;
    private final PmsFeignService pmsFeignService;

    @Override
    @GlobalTransactional
    public Result<Void> saveBatchItem(List<LadderDto> ladderDTOList) {
        if (ladderDTOList == null || ladderDTOList.isEmpty()) {
            return Result.error("阶梯价格不能为空");
        }
        for (LadderDto dto : ladderDTOList) {
            if (dto.getProductId() == null || dto.getProductCount() == null || dto.getProductCount() <= 0
                    || dto.getDiscount() == null || dto.getDiscount().compareTo(BigDecimal.ZERO) <= 0
                    || dto.getDiscount().compareTo(BigDecimal.ONE) > 0
                    || dto.getPrice() == null || dto.getPrice().compareTo(BigDecimal.ZERO) < 0) {
                return Result.error("阶梯价格规则不合法");
            }
            dto.setId(null);
        }
        List<Long> productIds = ladderDTOList.stream().map(LadderDto::getProductId).distinct().toList();
        lambdaUpdate().in(Ladder::getProductId, productIds).remove();
        saveBatch(BeanUtil.copyToList(ladderDTOList, Ladder.class));
        flashProductRelationService.lambdaUpdate()
                .in(FlashProductRelation::getProductId, productIds)
                .remove();
        fullReductionService.lambdaUpdate()
                .in(FullReduction::getProductId, productIds)
                .remove();

        List<ProductSmsDto> list = productIds.stream().map(id -> {
                    ProductSmsDto productSmsDto = new ProductSmsDto();
                    productSmsDto.setId(id);
                    productSmsDto.setPromotionType(2);
                    return productSmsDto;
                })
                .toList();
        pmsFeignService.updateBatch(list);

        return Result.success();
    }

    @Override
    @GlobalTransactional
    public Result<Void> removeBatchByProductIds(List<Long> productIds) {
        if (productIds == null || productIds.isEmpty()) {
            return Result.success();
        }
        lambdaUpdate()
                .in(Ladder::getProductId, productIds)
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
