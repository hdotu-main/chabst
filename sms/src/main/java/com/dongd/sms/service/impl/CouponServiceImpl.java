package com.dongd.sms.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.dongd.common.pojo.dto.pms.CategoryBasicDto;
import com.dongd.common.pojo.dto.pms.ProductBasicDto;
import com.dongd.common.pojo.dto.sms.CouponDto;
import com.dongd.common.util.PageResult;
import com.dongd.common.util.QueryAccessor;
import com.dongd.common.util.Result;
import com.dongd.sms.feign.PmsFeignService;
import com.dongd.sms.mapper.CouponMapper;
import com.dongd.sms.pojo.entity.Coupon;
import com.dongd.sms.pojo.entity.CouponCategoryRelation;
import com.dongd.sms.pojo.entity.CouponMemberRelation;
import com.dongd.sms.pojo.entity.CouponProductRelation;
import com.dongd.sms.pojo.qo.CouponQo;
import com.dongd.sms.pojo.vo.CouponVo;
import com.dongd.sms.service.ICouponCategoryRelationService;
import com.dongd.sms.service.ICouponMemberRelationService;
import com.dongd.sms.service.ICouponProductRelationService;
import com.dongd.sms.service.ICouponService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * <p>
 * 优惠券 服务实现类
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
@Service
@RequiredArgsConstructor
public class CouponServiceImpl extends ServiceImpl<CouponMapper, Coupon> implements ICouponService {

    private final ICouponCategoryRelationService couponCategoryRelationService;
    private final ICouponProductRelationService couponProductRelationService;
    private final PmsFeignService pmsFeignService;
    private final ICouponMemberRelationService couponMemberRelationService;

    @Override
    public CouponVo getDetailById(Long id) {
        return baseMapper.getDetailById(id);
    }

    @Override
    public Result<PageResult<Coupon>> pageItem(CouponQo couponQo) {
        QueryAccessor.access(couponQo);
        Page<Coupon> page = lambdaQuery()
                .like(couponQo.getName() != null, Coupon::getName, couponQo.getName())
                .eq(couponQo.getType() != null, Coupon::getType, couponQo.getType())
                .last(couponQo.getLast())
                .page(new Page<>(couponQo.getCurrent(), couponQo.getSize()));

        return Result.success(new PageResult<>(page.getTotal(), page.getRecords()));
    }

    @Override
    @Transactional
    public Result<Void> add(CouponDto couponDto) {
        if (couponDto.getUseScope() == null) {
            return Result.error("使用范围不能为空");
        }
        if (couponDto.getUseScope() == 0 && (CollUtil.isNotEmpty(couponDto.getCategoryIds()) || CollUtil.isNotEmpty(couponDto.getProductIds()))) {
            return Result.error("优惠券使用范围为全场，请勿填写分类和商品信息");
        }
        if (couponDto.getUseScope() == 1 && CollUtil.isNotEmpty(couponDto.getProductIds())) {
            return Result.error("优惠券使用范围为指定分类，请勿填写商品信息");
        }
        if (couponDto.getUseScope() == 2 && CollUtil.isNotEmpty(couponDto.getCategoryIds())) {
            return Result.error("优惠券使用范围为指定商品，请勿填写分类信息");
        }

        Coupon coupon = BeanUtil.copyProperties(couponDto, Coupon.class);
        save(coupon);

        if (CollUtil.isNotEmpty(couponDto.getCategoryIds())) {
            List<CategoryBasicDto> categoryBasicDTOList = pmsFeignService.listBasicCategoryByIds(couponDto.getCategoryIds()).getData();
            if (CollUtil.isEmpty(categoryBasicDTOList)) {
                return Result.error("商品分类不存在");
            }
            List<CouponCategoryRelation> couponCategoryRelationList = categoryBasicDTOList
                    .stream()
                    .map(item -> new CouponCategoryRelation(null, coupon.getId(), item.getId(), item.getName(), item.getParentName()))
                    .toList();
            couponCategoryRelationService.saveBatch(couponCategoryRelationList);
        }

        if (CollUtil.isNotEmpty(couponDto.getProductIds())) {
            List<ProductBasicDto> productBasicDTOList = pmsFeignService.listBasicProductByIds(couponDto.getProductIds()).getData();
            if (CollUtil.isEmpty(productBasicDTOList)) {
                return Result.error("商品不存在");
            }
            List<CouponProductRelation> couponProductRelationList = productBasicDTOList
                    .stream()
                    .map(item -> new CouponProductRelation(null, coupon.getId(), item.getId(), item.getName(), item.getProductSn()))
                    .toList();
            couponProductRelationService.saveBatch(couponProductRelationList);
        }

        return Result.success();
    }

    @Override
    @Transactional
    public Result<Void> modifyById(CouponDto couponDto) {
        if (couponDto.getId() == null || getById(couponDto.getId()) == null) {
            return Result.error("优惠券不存在");
        }
        Byte useScope = couponDto.getUseScope();
        if (useScope != null) {
            if (useScope == 0 && (CollUtil.isNotEmpty(couponDto.getCategoryIds()) || CollUtil.isNotEmpty(couponDto.getProductIds()))) {
                return Result.error("优惠券使用范围为全场，请勿填写分类和商品信息");
            }
            if (useScope == 1 && CollUtil.isNotEmpty(couponDto.getProductIds())) {
                return Result.error("优惠券使用范围为指定分类，请勿填写商品信息");
            }
            if (useScope == 2 && CollUtil.isNotEmpty(couponDto.getCategoryIds())) {
                return Result.error("优惠券使用范围为指定商品，请勿填写分类信息");
            }
        }

        Coupon coupon = BeanUtil.copyProperties(couponDto, Coupon.class);
        boolean updated = updateById(coupon);
        if (!updated) {
            return Result.error();
        }

        // 切换使用范围时清理不属于当前范围的旧关联
        if (useScope != null && useScope == 0) {
            couponCategoryRelationService.lambdaUpdate().eq(CouponCategoryRelation::getCouponId, coupon.getId()).remove();
            couponProductRelationService.lambdaUpdate().eq(CouponProductRelation::getCouponId, coupon.getId()).remove();
        } else if (useScope != null && useScope == 1) {
            couponProductRelationService.lambdaUpdate().eq(CouponProductRelation::getCouponId, coupon.getId()).remove();
        } else if (useScope != null && useScope == 2) {
            couponCategoryRelationService.lambdaUpdate().eq(CouponCategoryRelation::getCouponId, coupon.getId()).remove();
        }

        if (couponDto.getCategoryIds() != null) {
            couponCategoryRelationService.lambdaUpdate()
                    .eq(CouponCategoryRelation::getCouponId, coupon.getId())
                    .remove();
            if (CollUtil.isNotEmpty(couponDto.getCategoryIds())) {
                List<CategoryBasicDto> categoryBasicDTOList = pmsFeignService.listBasicCategoryByIds(couponDto.getCategoryIds()).getData();
                if (CollUtil.isEmpty(categoryBasicDTOList)) {
                    return Result.error("商品分类不存在");
                }
                List<CouponCategoryRelation> couponCategoryRelationList = categoryBasicDTOList
                        .stream()
                        .map(item -> new CouponCategoryRelation(null, coupon.getId(), item.getId(), item.getName(), item.getParentName()))
                        .toList();
                couponCategoryRelationService.saveBatch(couponCategoryRelationList);
            }
        }

        if (couponDto.getProductIds() != null) {
            couponProductRelationService.lambdaUpdate()
                    .eq(CouponProductRelation::getCouponId, coupon.getId())
                    .remove();
            if (CollUtil.isNotEmpty(couponDto.getProductIds())) {
                List<ProductBasicDto> productBasicDTOList = pmsFeignService.listBasicProductByIds(couponDto.getProductIds()).getData();
                if (CollUtil.isEmpty(productBasicDTOList)) {
                    return Result.error("商品不存在");
                }
                List<CouponProductRelation> couponProductRelationList = productBasicDTOList
                        .stream()
                        .map(item -> new CouponProductRelation(null, coupon.getId(), item.getId(), item.getName(), item.getProductSn()))
                        .toList();
                couponProductRelationService.saveBatch(couponProductRelationList);
            }
        }

        return Result.success();
    }

    @Override
    @Transactional
    public Result<Void> deleteBatchByIds(List<Long> ids) {
        removeBatchByIds(ids);
        couponCategoryRelationService.lambdaUpdate()
                .in(CouponCategoryRelation::getCouponId, ids)
                .remove();
        couponProductRelationService.lambdaUpdate()
                .in(CouponProductRelation::getCouponId, ids)
                .remove();
        couponMemberRelationService.lambdaUpdate()
                .in(CouponMemberRelation::getCouponId, ids)
                .remove();

        return Result.success();
    }

    @Override
    public Result<List<CouponDto>> listWholeByUserId(Long userId) {
        if (userId == null) {
            return Result.success(List.of());
        }
        List<CouponMemberRelation> relations = couponMemberRelationService.lambdaQuery()
                .eq(CouponMemberRelation::getMemberId, userId)
                .gt(CouponMemberRelation::getCouponCount, 0)
                .list();
        if (CollUtil.isEmpty(relations)) {
            return Result.success(List.of());
        }
        Map<Long, Integer> countMap = relations.stream()
                .collect(Collectors.toMap(CouponMemberRelation::getCouponId, CouponMemberRelation::getCouponCount, Integer::sum));
        LocalDateTime now = LocalDateTime.now();
        List<Coupon> coupons = lambdaQuery()
                .in(Coupon::getId, countMap.keySet())
                .eq(Coupon::getUseScope, (byte) 0)
                .le(Coupon::getBeginTime, now)
                .ge(Coupon::getEndTime, now)
                .list();
        List<CouponDto> couponDTOS = coupons.stream().map(coupon -> {
            CouponDto dto = BeanUtil.copyProperties(coupon, CouponDto.class);
            dto.setCount(countMap.getOrDefault(coupon.getId(), 0));
            return dto;
        }).toList();
        return Result.success(couponDTOS);
    }

    @Override
    public int increaseCollectedCount(Long couponId, LocalDateTime now) {
        return baseMapper.increaseCollectedCount(couponId, now);
    }
}