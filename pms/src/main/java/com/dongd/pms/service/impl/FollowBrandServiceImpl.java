package com.dongd.pms.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.dongd.common.util.Result;
import com.dongd.common.util.UserHolder;
import com.dongd.pms.mapper.FollowBrandMapper;
import com.dongd.pms.pojo.entity.Brand;
import com.dongd.pms.pojo.entity.FollowBrand;
import com.dongd.pms.service.IBrandService;
import com.dongd.pms.service.IFollowBrandService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Lazy;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

/**
 * <p>
 * 品牌关注表 服务实现类
 * </p>
 *
 * @author Ascence
 * @since 2026-02-01
 */
@Service
@RequiredArgsConstructor(onConstructor_ = @Lazy)
public class FollowBrandServiceImpl extends ServiceImpl<FollowBrandMapper, FollowBrand> implements IFollowBrandService {

    private final IBrandService brandService;

    @Override
    public Result<Void> followBrand(Long brandId) {
        Long memberId = UserHolder.getUserId();
        if (memberId == null) {
            return Result.error("用户未登录");
        }

        if (brandId == null) {
            return Result.error("品牌ID不能为空");
        }

        // 检查品牌是否存在
        Brand brand = brandService.getById(brandId);
        if (brand == null) {
            return Result.error("品牌不存在");
        }

        // 检查是否已关注
        LambdaQueryWrapper<FollowBrand> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(FollowBrand::getMemberId, memberId)
                .eq(FollowBrand::getBrandId, brandId);
        if (baseMapper.selectCount(queryWrapper) > 0) {
            return Result.error("已关注该品牌");
        }

        // 创建关注记录（并发重复提交时保持幂等）
        FollowBrand followBrand = new FollowBrand();
        followBrand.setMemberId(memberId);
        followBrand.setBrandId(brandId);
        try {
            baseMapper.insert(followBrand);
        } catch (DuplicateKeyException ignored) {
        }

        return Result.success();
    }

    @Override
    public Result<Void> unfollowBrand(Long brandId) {
        Long memberId = UserHolder.getUserId();
        if (memberId == null) {
            return Result.error("用户未登录");
        }

        if (brandId == null) {
            return Result.error("品牌ID不能为空");
        }

        // 删除关注记录
        LambdaQueryWrapper<FollowBrand> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(FollowBrand::getMemberId, memberId)
                .eq(FollowBrand::getBrandId, brandId);
        baseMapper.delete(queryWrapper);

        return Result.success();
    }

    @Override
    public Boolean isFollowing(Long brandId) {
        Long memberId = UserHolder.getUserId();
        if (memberId == null || brandId == null) {
            return false;
        }

        LambdaQueryWrapper<FollowBrand> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(FollowBrand::getMemberId, memberId)
                .eq(FollowBrand::getBrandId, brandId);
        return baseMapper.selectCount(queryWrapper) > 0;
    }

    @Override
    public List<Long> getFollowedBrandIds() {
        Long memberId = UserHolder.getUserId();
        if (memberId == null) {
            return List.of();
        }

        LambdaQueryWrapper<FollowBrand> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(FollowBrand::getMemberId, memberId);

        List<FollowBrand> followBrands = baseMapper.selectList(queryWrapper);
        return followBrands.stream()
                .map(FollowBrand::getBrandId)
                .filter(Objects::nonNull)
                .toList();
    }

    @Override
    public Long getFollowCount() {
        Long memberId = UserHolder.getUserId();
        if (memberId == null) {
            return 0L;
        }

        LambdaQueryWrapper<FollowBrand> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(FollowBrand::getMemberId, memberId);
        return baseMapper.selectCount(queryWrapper);
    }
}
