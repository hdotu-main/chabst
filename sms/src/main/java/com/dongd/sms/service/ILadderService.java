package com.dongd.sms.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.dongd.common.pojo.dto.sms.LadderDto;
import com.dongd.common.util.Result;
import com.dongd.sms.pojo.entity.Ladder;

import java.util.List;

/**
 * <p>
 * 商品阶梯价格 服务类
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
public interface ILadderService extends IService<Ladder> {

    Result<Void> saveBatchItem(List<LadderDto> ladderDTOList);

    Result<Void> removeBatchByProductIds(List<Long> productIds);
}
