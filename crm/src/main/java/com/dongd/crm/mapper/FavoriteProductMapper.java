package com.dongd.crm.mapper;

import com.dongd.crm.pojo.entity.FavoriteProduct;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;

/**
 * <p>
 *  Mapper 接口
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
public interface FavoriteProductMapper extends BaseMapper<FavoriteProduct> {

    int insertIgnore(@Param("memberId") Long memberId,
                     @Param("productId") Long productId,
                     @Param("createTime") LocalDateTime createTime);

    int deleteByMemberAndProduct(@Param("memberId") Long memberId,
                                 @Param("productId") Long productId);
}
