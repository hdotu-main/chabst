package com.dongd.crm.mapper;

import com.dongd.crm.pojo.entity.FavoriteStrategy;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;

/**
 * <p>
 * 收藏的博客 Mapper 接口
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
public interface FavoriteStrategyMapper extends BaseMapper<FavoriteStrategy> {

    int insertIgnore(@Param("memberId") Long memberId,
                     @Param("strategyId") Long strategyId,
                     @Param("createTime") LocalDateTime createTime);

    int deleteByMemberAndStrategy(@Param("memberId") Long memberId,
                                  @Param("strategyId") Long strategyId);
}
