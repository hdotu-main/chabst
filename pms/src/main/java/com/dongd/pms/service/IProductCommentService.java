package com.dongd.pms.service;

import com.dongd.common.pojo.dto.pms.ProductCommentDto;
import com.dongd.common.pojo.qo.BaseRollQo;
import com.dongd.common.util.PageResult;
import com.dongd.common.util.Result;
import com.dongd.pms.pojo.entity.ProductComment;
import com.baomidou.mybatisplus.extension.service.IService;
import com.dongd.pms.pojo.qo.ProductCommentQo;
import com.dongd.pms.pojo.qo.ProductCommentRollQo;
import com.dongd.pms.pojo.vo.ProductCommentRatingVo;

import java.util.List;

/**
 * <p>
 * 商品评价 服务类
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
public interface IProductCommentService extends IService<ProductComment> {

    PageResult<ProductComment> pageItem(ProductCommentQo productCommentQo);

    List<ProductComment> rollPageItem(ProductCommentRollQo productCommentRollQo);

    List<ProductComment> rollPageItemFromCurrentMember(BaseRollQo baseRollQo);

    ProductCommentRatingVo getCommentRating(Long productId);

    Result<Void> add(ProductCommentDto productCommentDto);

    /**
     * 查询当前用户在某订单中已评价的商品id列表
     */
    List<Long> getCommentedProductIds(Long orderId);
}
