package com.dongd.pms.mapper;

import com.dongd.pms.pojo.entity.ProductComment;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dongd.pms.pojo.vo.ProductCommentRatingVo;

/**
 * <p>
 * 商品评价 Mapper 接口
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
public interface ProductCommentMapper extends BaseMapper<ProductComment> {

    ProductCommentRatingVo getCommentRating(Long productId);
}
