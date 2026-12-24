package com.dongd.pms.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.dongd.common.pojo.dto.crm.MemberDto;
import com.dongd.common.pojo.dto.oms.OrderDetailDto;
import com.dongd.common.pojo.dto.oms.OrderItemDto;
import com.dongd.common.pojo.dto.pms.ProductCommentDto;
import com.dongd.common.pojo.qo.BaseRollQo;
import com.dongd.common.util.PageResult;
import com.dongd.common.util.QueryAccessor;
import com.dongd.common.util.Result;
import com.dongd.common.util.UserHolder;
import com.dongd.pms.feign.CrmFeignService;
import com.dongd.pms.feign.OmsFeignService;
import com.dongd.pms.mapper.ProductCommentMapper;
import com.dongd.pms.pojo.entity.ProductComment;
import com.dongd.pms.pojo.qo.ProductCommentQo;
import com.dongd.pms.pojo.qo.ProductCommentRollQo;
import com.dongd.pms.pojo.vo.ProductCommentRatingVo;
import com.dongd.pms.service.IProductCommentService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * <p>
 * 商品评价 服务实现类
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
@Service
@RequiredArgsConstructor
public class ProductCommentServiceImpl extends ServiceImpl<ProductCommentMapper, ProductComment> implements IProductCommentService {

    private final CrmFeignService crmFeignService;
    private final OmsFeignService omsFeignService;

    @Override
    public PageResult<ProductComment> pageItem(ProductCommentQo productCommentQo) {
        QueryAccessor.access(productCommentQo);
        Page<ProductComment> page = lambdaQuery()
                .eq(ProductComment::getProductId, productCommentQo.getProductId())
                .eq(productCommentQo.getStar() != null, ProductComment::getStar, productCommentQo.getStar())
                .eq(ProductComment::getStatus, productCommentQo.getStatus() != null ? productCommentQo.getStatus() : 1)
                .last(productCommentQo.getLast())
                .page(new Page<>(productCommentQo.getCurrent(), productCommentQo.getSize()));

        return new PageResult<>(page.getTotal(), page.getRecords());
    }

    @Override
    public List<ProductComment> rollPageItem(ProductCommentRollQo productCommentRollQo) {
        QueryAccessor.access(productCommentRollQo);
        return lambdaQuery()
                .eq(ProductComment::getProductId, productCommentRollQo.getProductId())
                .eq(productCommentRollQo.getStar() != null, ProductComment::getStar, productCommentRollQo.getStar())
                .eq(ProductComment::getStatus, 1)
                .apply(productCommentRollQo.getApply())
                .last(productCommentRollQo.getLast())
                .list();
    }

    @Override
    public List<ProductComment> rollPageItemFromCurrentMember(BaseRollQo baseRollQo) {
        Long userId = UserHolder.getUserId();
        if (userId == null) {
            return List.of();
        }
        QueryAccessor.access(baseRollQo);
        return lambdaQuery()
                .eq(ProductComment::getMemberId, userId)
                .eq(ProductComment::getStatus, 1)
                .apply(baseRollQo.getApply())
                .last(baseRollQo.getLast())
                .list();
    }

    @Override
    public ProductCommentRatingVo getCommentRating(Long productId) {
        return baseMapper.getCommentRating(productId);
    }

    @Override
    public Result<Void> add(ProductCommentDto productCommentDto) {
        OrderDetailDto orderDetailDto = omsFeignService.getById(productCommentDto.getOrderId()).getData();
        if (orderDetailDto == null)
            return Result.error("订单不存在");
        if (!orderDetailDto.getMemberId().equals(UserHolder.getUserId()))
            return Result.error("订单不属于此用户");
        if (orderDetailDto.getStatus() != 3)
            return Result.error("订单未完成");
        List<Long> productIds = orderDetailDto.getOrderItemList().stream().map(OrderItemDto::getProductId).toList();
        if (!productIds.contains(productCommentDto.getProductId()))
            return Result.error("订单不包含此商品");

        Long count = lambdaQuery()
                .eq(ProductComment::getOrderId, productCommentDto.getOrderId())
                .eq(ProductComment::getProductId, productCommentDto.getProductId())
                .count();
        if (count >= 1)
            return Result.error("不可重复评价");

        if (productCommentDto.getStar() == null || productCommentDto.getStar() < 1 || productCommentDto.getStar() > 5) {
            return Result.error("评分必须在1-5之间");
        }
        ProductComment productComment = BeanUtil.copyProperties(productCommentDto, ProductComment.class);
        MemberDto memberDto = crmFeignService.getById(UserHolder.getUserId()).getData();
        if (memberDto == null) {
            return Result.error("用户不存在");
        }
        productComment.setMemberId(UserHolder.getUserId());
        productComment.setMemberName(memberDto.getNickname());
        productComment.setMemberAvatar(memberDto.getAvatar());
        for (OrderItemDto orderItemDto : orderDetailDto.getOrderItemList()) {
            if (orderItemDto.getProductId().equals(productCommentDto.getProductId())) {
                productComment.setProductName(orderItemDto.getProductName());
                if (StrUtil.isBlank(productComment.getSkuValue())) {
                    productComment.setSkuValue(StrUtil.isNotBlank(orderItemDto.getSpecs()) ? orderItemDto.getSpecs() : "");
                }
                break;
            }
        }
        productComment.setStatus((byte) 1);

        save(productComment);


        return Result.success();
    }

    @Override
    public List<Long> getCommentedProductIds(Long orderId) {
        Long userId = UserHolder.getUserId();
        if (userId == null || orderId == null) {
            return List.of();
        }
        return lambdaQuery()
                .select(ProductComment::getProductId)
                .eq(ProductComment::getOrderId, orderId)
                .eq(ProductComment::getMemberId, userId)
                .list()
                .stream()
                .map(ProductComment::getProductId)
                .filter(java.util.Objects::nonNull)
                .distinct()
                .toList();
    }
}
