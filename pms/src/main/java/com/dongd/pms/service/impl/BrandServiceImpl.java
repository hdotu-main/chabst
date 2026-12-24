package com.dongd.pms.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.dongd.common.constant.RedisConstant;
import com.dongd.common.pojo.dto.pms.BrandDto;
import com.dongd.common.util.*;
import com.dongd.pms.mapper.BrandMapper;
import com.dongd.pms.pojo.entity.Brand;
import com.dongd.pms.pojo.entity.CategoryBrandRelation;
import com.dongd.pms.pojo.entity.FollowBrand;
import com.dongd.pms.pojo.qo.BrandQo;
import com.dongd.pms.pojo.vo.BrandDetailVo;
import com.dongd.pms.pojo.vo.BrandVo;
import com.dongd.pms.service.IBrandService;
import com.dongd.pms.service.ICategoryBrandRelationService;
import org.springframework.data.redis.core.StringRedisTemplate;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * <p>
 * 品牌 服务实现类
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
@Service
@RequiredArgsConstructor
public class BrandServiceImpl extends ServiceImpl<BrandMapper, Brand> implements IBrandService {

    private final MinioUtil minioUtil;
    private final CacheUtil cacheUtil;
    private final ICategoryBrandRelationService categoryBrandRelationService;
    private final com.dongd.pms.service.IFollowBrandService followBrandService;
    private final StringRedisTemplate template;

    @Override
    public List<BrandVo> listByCategoryId(Long categoryId) {
        return cacheUtil.getCacheList(
                RedisConstant.BRAND_KEY + categoryId,
                RedisConstant.BRAND_TTL,
                TimeUnit.MINUTES,
                RedisConstant.BRAND_LOCK,
                baseMapper::listByCategoryId,
                categoryId,
                BrandVo.class
        );
    }

    @Override
    public List<BrandVo> pageByCategoryId(Long categoryId, Long current, Long size) {
        List<Long> brandIds = categoryBrandRelationService.lambdaQuery()
                .eq(CategoryBrandRelation::getCategoryId, categoryId)
                .list()
                .stream()
                .map(CategoryBrandRelation::getBrandId)
                .toList();

        if (CollUtil.isEmpty(brandIds)) {
            return List.of();
        }
        long pageNo = current == null || current < 1 ? 1 : current;
        long pageSize = size == null || size < 1 ? 10 : Math.min(size, 100L);
        Page<Brand> page = lambdaQuery()
                .in(Brand::getId, brandIds)
                .eq(Brand::getStatus, (byte) 1)
                .page(new Page<>(pageNo, pageSize));
        return BeanUtil.copyToList(page.getRecords(), BrandVo.class);
    }

    @Override
    public PageResult<BrandVo> pageItem(BrandQo brandQo) {
        QueryAccessor.access(brandQo);
        Page<Brand> page = lambdaQuery()
                .like(brandQo.getName() != null, Brand::getName, brandQo.getName())
                .last(brandQo.getLast())
                .page(new Page<>(brandQo.getCurrent(), brandQo.getSize()));

        return new PageResult<>(page.getTotal(), BeanUtil.copyToList(page.getRecords(), BrandVo.class));
    }

    @Override
    @Transactional
    public Result<Void> deleteBatchByIds(List<Long> ids) {
        categoryBrandRelationService.lambdaUpdate()
                .in(CategoryBrandRelation::getBrandId, ids)
                .remove();
        followBrandService.lambdaUpdate()
                .in(FollowBrand::getBrandId, ids)
                .remove();
        List<String> logoList = listByIds(ids).stream()
                .map(Brand::getLogo)
                .filter(StrUtil::isNotBlank)
                .toList();
        if (CollUtil.isNotEmpty(logoList)) {
            minioUtil.removeUrlList(logoList);
        }
        boolean result = removeBatchByIds(ids);
        evictCache();
        return result ? Result.success() : Result.error();
    }

    private void evictCache() {
        Set<String> keys = template.keys(RedisConstant.BRAND_KEY + "*");
        if (CollUtil.isNotEmpty(keys)) {
            template.delete(keys);
        }
    }

    @Override
    @Transactional
    public Result<Void> add(BrandDto brandDto) {
        Brand brand = BeanUtil.copyProperties(brandDto, Brand.class);
        boolean result = save(brand);
        if (!result) return Result.error();
        if (CollUtil.isNotEmpty(brandDto.getCategoryIds())) {
            categoryBrandRelationService.saveBatch(
                    brandDto.getCategoryIds().stream()
                            .distinct()
                            .map(categoryId -> new CategoryBrandRelation(null, categoryId, brand.getId()))
                            .toList()
            );
        }
        evictCache();
        return Result.success();
    }

    @Override
    @Transactional
    public Result<Void> modifyById(BrandDto brandDto) {
        boolean result = updateById(BeanUtil.copyProperties(brandDto, Brand.class));
        if (!result)
            return Result.error();
        if (brandDto.getCategoryIds() != null) {
            categoryBrandRelationService.lambdaUpdate()
                    .eq(CategoryBrandRelation::getBrandId, brandDto.getId())
                    .remove();
            if (CollUtil.isNotEmpty(brandDto.getCategoryIds())) {
                categoryBrandRelationService.saveBatch(
                        brandDto.getCategoryIds().stream()
                                .distinct()
                                .map(categoryId -> new CategoryBrandRelation(null, categoryId, brandDto.getId()))
                                .toList()
                );
            }
        }
        evictCache();
        return Result.success();
    }

    @Override
    public Result<Void> updateBatchStatus(List<Long> ids) {
        boolean result = lambdaUpdate()
                .in(Brand::getId, ids)
                .setSql("status = CASE WHEN status = 0 THEN 1 ELSE 0 END")
                .update();
        evictCache();
        return result ? Result.success() : Result.error();
    }

    @Override
    public String uploadLogo(MultipartFile file) {
        return minioUtil.upload(file);
    }

    @Override
    public Result<Void> removeLogo(String logo) {
        minioUtil.removeUrl(logo);
        return Result.success();
    }

    @Override
    public List<BrandVo> rollPageFollowedBrands(Long lastBrandId) {
        // 获取当前用户关注的品牌ID列表
        List<Long> followedBrandIds = followBrandService.getFollowedBrandIds();

        if (CollUtil.isEmpty(followedBrandIds)) {
            return List.of();
        }

        // 根据品牌ID滚动分页查询
        com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<Brand> queryWrapper = new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<>();
        queryWrapper.in(Brand::getId, followedBrandIds);
        queryWrapper.eq(Brand::getStatus, (byte) 1);
        if (lastBrandId != null) {
            queryWrapper.lt(Brand::getId, lastBrandId);
        }
        queryWrapper.orderByDesc(Brand::getId);
        queryWrapper.last("LIMIT 10");

        List<Brand> brandList = baseMapper.selectList(queryWrapper);
        return BeanUtil.copyToList(brandList, BrandVo.class);
    }

    @Override
    public BrandDetailVo getBrandDetailById(Long id) {
        Brand brand = getById(id);
        if (brand == null) {
            return null;
        }
        BrandDetailVo brandDetailVo = BeanUtil.copyProperties(brand, BrandDetailVo.class);
        Long userId = UserHolder.getUserId();
        boolean followStatus = userId != null && followBrandService
                .lambdaQuery()
                .eq(FollowBrand::getBrandId, id)
                .eq(FollowBrand::getMemberId, userId)
                .exists();
        brandDetailVo.setFollowStatus(followStatus);
        return brandDetailVo;
    }
}
