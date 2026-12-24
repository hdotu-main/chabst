package com.dongd.pms.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.dongd.common.constant.RedisConstant;
import com.dongd.common.pojo.dto.pms.CategoryBasicDto;
import com.dongd.common.pojo.dto.pms.CategoryDto;
import com.dongd.common.util.*;
import com.dongd.pms.feign.SmsFeignService;
import com.dongd.pms.mapper.CategoryMapper;
import com.dongd.pms.pojo.entity.Category;
import com.dongd.pms.pojo.entity.CategoryAttributeRelation;
import com.dongd.pms.pojo.entity.CategoryBrandRelation;
import com.dongd.pms.pojo.qo.CategoryQo;
import com.dongd.pms.pojo.vo.CategoryVo;
import com.dongd.pms.service.ICategoryAttributeRelationService;
import com.dongd.pms.service.ICategoryBrandRelationService;
import com.dongd.pms.service.ICategoryService;
import com.dongd.pms.service.ISubjectProductRelationService;
import org.springframework.data.redis.core.StringRedisTemplate;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * <p>
 * 商品分类 服务实现类
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
@Service
@RequiredArgsConstructor
public class CategoryServiceImpl extends ServiceImpl<CategoryMapper, Category> implements ICategoryService {

    private final CacheUtil cacheUtil;
    private final MinioUtil minioUtil;
    private final ICategoryAttributeRelationService categoryAttributeRelationService;
    private final ICategoryBrandRelationService categoryBrandRelationService;
    private final ISubjectProductRelationService subjectProductRelationService;
    private final StringRedisTemplate template;

    @Override
    public List<CategoryVo> listTree() {
        return cacheUtil.getCacheList(
                RedisConstant.CATEGORY_KEY,
                RedisConstant.CATEGORY_TTL,
                TimeUnit.MINUTES,
                RedisConstant.CATEGORY_LOCK,
                this::listAllTree,
                CategoryVo.class
        );
    }

    private List<CategoryVo> listAllTree() {
        List<Category> categoryList = list();
        return categoryList.
                stream()
                .filter(category -> category.getLevel().equals(1))
                .map(category -> {
                    CategoryVo categoryVo = BeanUtil.copyProperties(category, CategoryVo.class);
                    categoryVo.setChildren(getChildren(category.getId(), categoryList));
                    return categoryVo;
                })
                .toList();
    }

    private List<CategoryVo> getChildren(Long parentId, List<Category> categoryList) {
        return categoryList
                .stream()
                .filter(category -> category.getParentId().equals(parentId))
                .map(category -> {
                    CategoryVo categoryVo = BeanUtil.copyProperties(category, CategoryVo.class);
                    categoryVo.setChildren(getChildren(category.getId(), categoryList));
                    return categoryVo;
                })
                .toList();
    }

    @Override
    public List<CategoryVo> listLevelOne() {
        return listTree()
                .stream()
                .filter(categoryVo -> categoryVo.getStatus() == 1)
                .peek(categoryVo -> categoryVo.setChildren(null))
                .toList();
    }

    @Override
    public List<CategoryVo> listLevelTwo(Long oneId) {
        List<CategoryVo> categoryVOList = listTree();
        for (CategoryVo categoryVo : categoryVOList) {
            if (categoryVo.getId().equals(oneId)) {
                if (CollUtil.isEmpty(categoryVo.getChildren())) {
                    return Collections.emptyList();
                }
                return categoryVo
                        .getChildren()
                        .stream()
                        .filter(item -> item.getStatus() == 1)
                        .peek(item -> item.setChildren(null))
                        .toList();
            }
        }

        return Collections.emptyList();
    }

    @Override
    public List<CategoryVo> listLevelThree(Long twoId) {
        List<CategoryVo> categoryVOList = listTree();
        for (CategoryVo categoryVo : categoryVOList) {
            if (CollUtil.isEmpty(categoryVo.getChildren())) {
                continue;
            }
            for (CategoryVo child : categoryVo.getChildren()) {
                if (child.getId().equals(twoId))
                    return CollUtil.isEmpty(child.getChildren()) ? Collections.emptyList() : child
                            .getChildren()
                            .stream()
                            .filter(item -> item.getStatus() == 1)
                            .toList();
            }
        }

        return Collections.emptyList();
    }

    @Override
    public PageResult<Category> pageItem(CategoryQo categoryQo) {
        QueryAccessor.access(categoryQo);

        Page<Category> page = lambdaQuery()
                .eq(categoryQo.getParentId() != null, Category::getParentId, categoryQo.getParentId())
                .last(categoryQo.getLast())
                .page(new Page<>(categoryQo.getCurrent(), categoryQo.getSize()));

        return new PageResult<>(page.getTotal(), page.getRecords());
    }

    @Override
    @Transactional
    public Result<Void> deleteBatch(List<Long> ids) {
        List<Long> allIds = new ArrayList<>(ids);
        List<Category> allCategories = list();
        for (Long id : ids) {
            collectChildren(id, allCategories, allIds);
        }
        List<Long> distinctIds = allIds.stream().distinct().toList();
        categoryBrandRelationService.lambdaUpdate()
                .in(CategoryBrandRelation::getCategoryId, distinctIds)
                .remove();
        categoryAttributeRelationService.lambdaUpdate()
                .in(CategoryAttributeRelation::getCategoryId, distinctIds)
                .remove();
        List<String> iconList = listByIds(distinctIds).stream()
                .map(Category::getIcon)
                .filter(StrUtil::isNotBlank)
                .toList();
        if (CollUtil.isNotEmpty(iconList)) {
            minioUtil.removeUrlList(iconList);
        }
        boolean result = removeBatchByIds(distinctIds);
        evictCache();
        return result ? Result.success() : Result.error();
    }

    private void collectChildren(Long parentId, List<Category> allCategories, List<Long> result) {
        for (Category category : allCategories) {
            if (parentId.equals(category.getParentId())) {
                result.add(category.getId());
                collectChildren(category.getId(), allCategories, result);
            }
        }
    }

    private void evictCache() {
        template.delete(RedisConstant.CATEGORY_KEY);
    }

    @Override
    public Result<Void> modifyById(CategoryDto categoryDto) {
        Category existing = getById(categoryDto.getId());
        if (existing == null) {
            return Result.error("分类不存在");
        }
        Category category = BeanUtil.copyProperties(categoryDto, Category.class);

        if (category.getParentId() != null) {
            if (category.getParentId() == 0) {
                category.setParentId(0L);
                category.setLevel(1);
            } else {
                if (category.getParentId().equals(category.getId())) {
                    return Result.error("父分类不能是自己");
                }
                Category parent = getById(category.getParentId());
                if (parent == null) {
                    return Result.error("父分类不存在");
                }
                // 禁止将分类挂到自己的子分类下形成环
                if (isDescendant(category.getId(), parent)) {
                    return Result.error("父分类不能是自己的子分类");
                }
                if (parent.getLevel() != null && parent.getLevel() >= 3) {
                    return Result.error("分类层级不能超过三级");
                }
                category.setLevel(parent.getLevel() + 1);
            }
        }

        try {
            boolean result = updateById(category);
            if (!result) return Result.error();
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
        evictCache();
        return Result.success();
    }

    private boolean isDescendant(Long categoryId, Category candidateParent) {
        Category current = candidateParent;
        int depth = 0;
        while (current != null && depth++ < 10) {
            if (categoryId.equals(current.getParentId())) {
                return true;
            }
            if (current.getParentId() == null || current.getParentId() == 0) {
                break;
            }
            current = getById(current.getParentId());
        }
        return false;
    }

    @Override
    public Result<Void> add(CategoryDto categoryDto) {
        Category category = BeanUtil.copyProperties(categoryDto, Category.class);
        category.setId(null);

        if (categoryDto.getParentId() == null || categoryDto.getParentId() == 0) {
            category.setParentId(0L);
            category.setLevel(1);
        } else {
            Category parent = getById(categoryDto.getParentId());
            if (parent == null) {
                return Result.error("父分类不存在");
            }
            if (parent.getLevel() != null && parent.getLevel() >= 3) {
                return Result.error("分类层级不能超过三级");
            }
            category.setLevel(parent.getLevel() + 1);
        }

        try {
            boolean result = save(category);
            if (!result) return Result.error();
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
        evictCache();
        return Result.success();
    }

    @Override
    public Result<Void> updateBatchNavigation(List<Long> ids) {
        boolean result = lambdaUpdate()
                .in(Category::getId, ids)
                .setSql("navigation_status = CASE WHEN navigation_status = 0 THEN 1 ELSE 0 END")
                .update();
        evictCache();
        return result ? Result.success() : Result.error();
    }

    @Override
    public Result<Void> updateBatchStatus(List<Long> ids) {
        boolean result = lambdaUpdate()
                .in(Category::getId, ids)
                .setSql("status = CASE WHEN status = 0 THEN 1 ELSE 0 END")
                .update();
        evictCache();
        return result ? Result.success() : Result.error();
    }

    @Override
    public String uploadIcon(MultipartFile file) {
        return minioUtil.upload(file);
    }

    @Override
    public Result<Void> removeIcon(String icon) {
        minioUtil.removeUrl(icon);
        return Result.success();
    }

    @Override
    public List<CategoryBasicDto> listBasicByIds(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return Collections.emptyList();
        }
        List<Category> categoryList = listByIds(ids);
        Map<Long, Category> categoryMap = categoryList.stream()
                .collect(java.util.stream.Collectors.toMap(Category::getId, c -> c, (a, b) -> a));
        List<Long> parentIds = categoryList.stream()
                .map(Category::getParentId)
                .filter(pid -> pid != null && pid != 0)
                .distinct()
                .toList();
        Map<Long, Category> parentMap = CollUtil.isEmpty(parentIds) ? Collections.emptyMap()
                : listByIds(parentIds).stream().collect(java.util.stream.Collectors.toMap(Category::getId, c -> c, (a, b) -> a));
        List<CategoryBasicDto> result = new ArrayList<>();
        for (Long id : ids) {
            Category category = categoryMap.get(id);
            if (category == null) {
                continue;
            }
            Category parent = parentMap.get(category.getParentId());
            result.add(new CategoryBasicDto(category.getId(), category.getName(), parent != null ? parent.getName() : null));
        }
        return result;
    }

    @Override
    public CategoryVo getOneTreeByLevelOneId(Long oneId) {
        if (oneId == null) {
            return null;
        }
        List<CategoryVo> tree = listTree();
        if (CollUtil.isEmpty(tree)) {
            return null;
        }
        return tree.stream()
                .filter(item -> oneId.equals(item.getId()))
                .findFirst()
                .orElse(null);
    }

    @Override
    public List<CategoryBasicDto> listBySubjectId(Long subjectId) {
        List<Long> productIds = subjectProductRelationService.listProductIdsBySubjectId(subjectId);
        if (CollUtil.isEmpty(productIds)) {
            return Collections.emptyList();
        }
        return baseMapper.listByProductIds(productIds);
    }

    @Override
    public List<CategoryVo> listByBrandId(Long brandId) {
        List<Long> categoryIds = categoryBrandRelationService
                .lambdaQuery()
                .eq(CategoryBrandRelation::getBrandId, brandId)
                .list()
                .stream()
                .map(CategoryBrandRelation::getCategoryId)
                .toList();

        if (CollUtil.isEmpty(categoryIds)) {
            return Collections.emptyList();
        }
        List<Category> categoryList = lambdaQuery()
                .in(Category::getId, categoryIds)
                .eq(Category::getStatus, (byte) 1)
                .eq(Category::getLevel, 1)
                .list();

        return BeanUtil.copyToList(categoryList, CategoryVo.class);
    }
}
