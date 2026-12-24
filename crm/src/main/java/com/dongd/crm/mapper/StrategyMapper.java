package com.dongd.crm.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dongd.crm.pojo.entity.Strategy;
import com.dongd.crm.pojo.qo.StrategyMineQo;
import com.dongd.crm.pojo.qo.StrategyQo;
import com.dongd.crm.pojo.qo.StrategyTopicQo;
import com.dongd.crm.pojo.vo.StrategyDetailVo;
import com.dongd.crm.pojo.vo.StrategyVo;

import java.time.LocalDateTime;
import java.util.List;

/**
 * <p>
 * 攻略 Mapper 接口
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
public interface StrategyMapper extends BaseMapper<Strategy> {

    List<StrategyVo> rollPageByCateId(StrategyQo strategyQo);

    List<StrategyVo> rollPageFavorite(LocalDateTime lastTime, Long memberId);

    StrategyDetailVo getDetail(Long strategyId, Long memberId);

    List<Long> listFollowIdsWhoNeed2BePull(Long memberId);

    List<StrategyVo> rollPageByMemberId(Long memberId, LocalDateTime lastCreateTime);

    List<StrategyVo> rollPageMine(StrategyMineQo strategyMineQo);

    List<StrategyVo> listByIds(List<Long> strategyIds);

    List<StrategyVo> rollPageByTopicId(StrategyTopicQo strategyTopicQo);

    /**
     * 查询攻略推荐候选（用于按商品/分类召回并按推荐分数排序）
     *
     * @param strategyQo 查询条件
     * @return 候选攻略列表
     */
    List<StrategyVo> listRecommendCandidates(StrategyQo strategyQo);
}
