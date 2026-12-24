package com.dongd.sms.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.dongd.common.pojo.dto.sms.FullReductionDto;
import com.dongd.common.util.Result;
import com.dongd.sms.pojo.entity.FullReduction;

import java.util.List;

/**
 * <p>
 * 商品满减 服务类
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
public interface IFullReductionService extends IService<FullReduction> {

    Result<Void> saveBatchItem(List<FullReductionDto> fullReductionDTOS);

    Result<Void> removeBatchByProductId(List<Long> productIds);
}
