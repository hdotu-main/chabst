package com.dongd.pms.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.dongd.common.constant.RedisConstant;
import com.dongd.common.pojo.dto.pms.SubjectProductRelationDto;
import com.dongd.common.pojo.dto.pms.AttributeValueDto;
import com.dongd.common.pojo.dto.pms.PhotoSearchQo;
import com.dongd.common.pojo.dto.pms.ProductDto;
import com.dongd.common.pojo.dto.sms.FullReductionDto;
import com.dongd.common.pojo.dto.sms.LadderDto;
import com.dongd.common.pojo.dto.pms.SkuStockDto;
import com.dongd.common.util.*;
import com.dongd.pms.feign.*;
import com.dongd.pms.mapper.PhotoMapper;
import com.dongd.pms.mapper.ProductMapper;
import com.dongd.pms.pojo.entity.*;
import com.dongd.pms.pojo.qo.ProductQo;
import com.dongd.pms.pojo.qo.ProductRecommendQo;
import com.dongd.pms.pojo.vo.ProductHistoryVo;
import com.dongd.pms.pojo.vo.ProductVo;
import com.dongd.pms.service.*;
import com.dongd.pms.util.VectorUtil;
import io.seata.spring.annotation.GlobalTransactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.util.DigestUtils;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.stream.Collectors;

/**
 * <p>
 * 商品 服务实现类
 * </p>
 *
 * @author Ascence
 * @since 2026-01-01
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ProductServiceImpl extends ServiceImpl<ProductMapper, Product> implements IProductService {

    private final IAttributeValueService attributeValueService;
    private final IProductCommentService productCommentService;
    private final IProductReplyService productReplyService;
    private final IPhotoService photoService;
    private final MinioUtil minioUtil;
    private final ICategoryService categoryService;
    private final IBrandService brandService;
    private final PmsFeignService pmsFeignService;
    private final CrmFeignService crmFeignService;
    private final SmsFeignService smsFeignService;
    private final ISubjectProductRelationService subjectProductRelationService;
    private final SearchFeignService searchFeignService;
    private final StringRedisTemplate template;
    private final VectorUtil vectorUtil;
    private final PhotoMapper photoMapper;
    private final Executor ioExecutor;

    /**
     * 图片搜图最大余弦距离阈值，超过该值的商品视为不相关
     */
    @org.springframework.beans.factory.annotation.Value("${pms.vector.max-distance:0.15}")
    private double vectorMaxDistance;

    @Override
    public void updateBatchForSms(List<com.dongd.common.pojo.dto.pms.ProductSmsDto> list) {
        if (CollUtil.isEmpty(list)) {
            return;
        }
        for (com.dongd.common.pojo.dto.pms.ProductSmsDto dto : list) {
            if (dto.getId() == null) {
                continue;
            }
            boolean isFlash = dto.getPromotionType() != null && dto.getPromotionType() == 4;
            lambdaUpdate()
                    .eq(Product::getId, dto.getId())
                    .set(Product::getPromotionType, dto.getPromotionType())
                    .set(Product::getPromotionPrice, isFlash ? dto.getPromotionPrice() : null)
                    .set(Product::getPromotionLimit, isFlash ? dto.getPromotionLimit() : null)
                    .set(Product::getPromotionStartTime, isFlash ? dto.getPromotionStartTime() : null)
                    .set(Product::getPromotionEndTime, isFlash ? dto.getPromotionEndTime() : null)
                    .update();
        }
    }

    @Override
    public ProductVo getBasicById(Long id) {
        return baseMapper.getDetailById(id);
    }

    @Override
    public PageResult<Product> pageItem(ProductQo productQo) {
        QueryAccessor.access(productQo);
        Page<Product> page = lambdaQuery()
                .like(productQo.getProductSn() != null, Product::getProductSn, productQo.getProductSn())
                .like(productQo.getName() != null, Product::getName, productQo.getName())
                .eq(productQo.getStatus() != null, Product::getStatus, productQo.getStatus())
                .eq(productQo.getCategoryId() != null, Product::getCategoryId, productQo.getCategoryId())
                .eq(productQo.getBrandId() != null, Product::getBrandId, productQo.getBrandId())
                .last(productQo.getLast())
                .page(new Page<>(productQo.getCurrent(), productQo.getSize()));

        return new PageResult<>(page.getTotal(), page.getRecords());
    }

    @Override
    public PageResult<Product> recommend(ProductRecommendQo recommendQo) {
        long current = recommendQo.getCurrent() == null || recommendQo.getCurrent() < 1 ? 1 : recommendQo.getCurrent();
        long size = recommendQo.getSize() == null || recommendQo.getSize() < 1 ? 20 : Math.min(recommendQo.getSize(), 50);

        List<Product> candidates = lambdaQuery()
                .select(Product.class, field -> !"embedding".equals(field.getProperty()))
                .eq(Product::getStatus, (byte) 1)
                .eq(recommendQo.getCategoryId() != null, Product::getCategoryId, recommendQo.getCategoryId())
                .eq(recommendQo.getBrandId() != null, Product::getBrandId, recommendQo.getBrandId())
                .list();
        if (CollUtil.isEmpty(candidates)) {
            return new PageResult<>(0L, List.of());
        }

        // 同一次刷新翻页使用相同 seed 保证顺序稳定；每次下拉刷新前端会重新生成 seed
        long seed = recommendQo.getSeed() != null && recommendQo.getSeed() != 0L
                ? recommendQo.getSeed()
                : System.nanoTime();

        // 用户偏好：根据浏览历史和收藏商品的分类/品牌加权
        Map<Long, Double> categoryPref = new HashMap<>();
        Map<Long, Double> brandPref = new HashMap<>();
        Set<Long> interactedIds = new HashSet<>();
        Long userId = UserHolder.getUserId();
        if (userId != null) {
            loadUserPreference(userId, categoryPref, brandPref, interactedIds);
        }
        double maxCategoryPref = categoryPref.values().stream().mapToDouble(Double::doubleValue).max().orElse(0.0);
        double maxBrandPref = brandPref.values().stream().mapToDouble(Double::doubleValue).max().orElse(0.0);
        double maxSale = candidates.stream()
                .mapToDouble(p -> p.getSaleCount() == null ? 0 : p.getSaleCount())
                .max().orElse(0.0);
        double logMaxSale = Math.log1p(maxSale);

        Map<Long, Double> scoreMap = new HashMap<>(candidates.size());
        for (Product product : candidates) {
            // 随机因子保证每次刷新顺序都会变化
            double score = seededRandom(seed, product.getId()) * 4.0;
            if (product.getRecommendStatus() != null && product.getRecommendStatus() == 1) {
                score += 2.2;
            }
            if (product.getNewStatus() != null && product.getNewStatus() == 1) {
                score += 0.5;
            }
            if (logMaxSale > 0 && product.getSaleCount() != null && product.getSaleCount() > 0) {
                score += Math.log1p(product.getSaleCount()) / logMaxSale * 1.2;
            }
            if (maxCategoryPref > 0 && product.getCategoryId() != null) {
                Double pref = categoryPref.get(product.getCategoryId());
                if (pref != null) {
                    score += pref / maxCategoryPref * 2.0;
                }
            }
            if (maxBrandPref > 0 && product.getBrandId() != null) {
                Double pref = brandPref.get(product.getBrandId());
                if (pref != null) {
                    score += pref / maxBrandPref * 1.0;
                }
            }
            // 已浏览/已收藏的商品适当降权，让每次刷新的推荐更有新鲜感
            if (interactedIds.contains(product.getId())) {
                score -= 1.0;
            }
            scoreMap.put(product.getId(), score);
        }

        candidates.sort(Comparator
                .comparingDouble((Product p) -> scoreMap.getOrDefault(p.getId(), 0.0)).reversed()
                .thenComparing(Product::getId, Comparator.nullsLast(Comparator.naturalOrder())));

        int fromIndex = (int) Math.min((current - 1) * size, candidates.size());
        int toIndex = (int) Math.min(fromIndex + size, candidates.size());
        return new PageResult<>((long) candidates.size(), new ArrayList<>(candidates.subList(fromIndex, toIndex)));
    }

    /**
     * 根据用户浏览历史和收藏商品统计分类/品牌偏好
     */
    private void loadUserPreference(Long userId,
                                    Map<Long, Double> categoryPref,
                                    Map<Long, Double> brandPref,
                                    Set<Long> interactedIds) {
        Map<Long, Double> productWeights = new HashMap<>();
        try {
            Set<String> recentIds = template.opsForZSet()
                    .reverseRange(RedisConstant.PRODUCT_HISTORY + userId, 0, 49);
            if (CollUtil.isNotEmpty(recentIds)) {
                int rank = 0;
                for (String idStr : recentIds) {
                    try {
                        long productId = Long.parseLong(idStr);
                        productWeights.merge(productId, 1.0 / (1 + rank * 0.15), Double::sum);
                        rank++;
                    } catch (NumberFormatException ignored) {
                        // 忽略异常数据
                    }
                }
            }
        } catch (Exception e) {
            log.warn("读取用户浏览历史失败: userId={}, error={}", userId, e.getMessage());
        }
        try {
            List<Long> favoriteIds = crmFeignService.listFavoriteProductIds().getData();
            if (CollUtil.isNotEmpty(favoriteIds)) {
                for (Long favoriteId : favoriteIds) {
                    if (favoriteId != null) {
                        productWeights.merge(favoriteId, 1.5, Double::sum);
                    }
                }
            }
        } catch (Exception e) {
            log.warn("读取用户收藏商品失败: userId={}, error={}", userId, e.getMessage());
        }
        if (productWeights.isEmpty()) {
            return;
        }
        interactedIds.addAll(productWeights.keySet());
        Map<Long, Product> prefProducts;
        try {
            prefProducts = listByIds(productWeights.keySet()).stream()
                    .collect(Collectors.toMap(Product::getId, p -> p, (a, b) -> a));
        } catch (Exception e) {
            log.warn("查询用户偏好商品失败: userId={}, error={}", userId, e.getMessage());
            return;
        }
        productWeights.forEach((productId, weight) -> {
            Product product = prefProducts.get(productId);
            if (product == null) {
                return;
            }
            if (product.getCategoryId() != null) {
                categoryPref.merge(product.getCategoryId(), weight, Double::sum);
            }
            if (product.getBrandId() != null) {
                brandPref.merge(product.getBrandId(), weight, Double::sum);
            }
        });
    }

    /**
     * 基于 seed 和商品 id 生成稳定的伪随机数（0~1）
     */
    private static double seededRandom(long seed, long productId) {
        long z = seed + productId * 0x9E3779B97F4A7C15L;
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        z = z ^ (z >>> 31);
        return (z >>> 11) * 0x1.0p-53;
    }

    @Override
    @GlobalTransactional
    public Result<Void> deleteBatchByIds(List<Long> ids) {
        attributeValueService.lambdaUpdate()
                .in(AttributeValue::getProductId, ids)
                .remove();
        productCommentService.lambdaUpdate()
                .in(ProductComment::getProductId, ids)
                .remove();
        productReplyService.lambdaUpdate()
                .in(ProductReply::getProductId, ids)
                .remove();

        smsFeignService.removeBatchFullReductionByProductId(ids);
        smsFeignService.removeBatchLadderByProductIds(ids);
        pmsFeignService.removeBatchByProductIds(ids);
        subjectProductRelationService.removeBatchByProductIds(ids);

        List<Photo> photoList = photoService.lambdaQuery()
                .in(Photo::getProductId, ids)
                .list();
        List<String> photoUrls = photoList.stream().map(Photo::getUrl).filter(StrUtil::isNotBlank).toList();
        if (CollUtil.isNotEmpty(photoUrls)) {
            minioUtil.removeUrlList(photoUrls);
        }
        photoService.removeBatchByIds(photoList.stream().map(Photo::getId).toList());
        removeBatchByIds(ids);
        searchFeignService.removeBatchByIds(ids);

        return Result.success();
    }

    @Override
    @GlobalTransactional
    public Result<Void> add(ProductDto productDto) {
        Product product = BeanUtil.copyProperties(productDto, Product.class);
        product.setId(null);

        Category category = categoryService.getById(productDto.getCategoryId());
        if (category == null) {
            return Result.error("商品分类不存在");
        }
        Brand brand = brandService.getById(productDto.getBrandId());
        if (brand == null) {
            return Result.error("商品品牌不存在");
        }
        product.setCategoryName(category.getName());
        product.setBrandName(brand.getName());
        // 补齐数据库非空字段默认值
        if (product.getSubTitle() == null) product.setSubTitle("");
        if (product.getDescription() == null) product.setDescription("");
        if (product.getPromotionPrice() == null) product.setPromotionPrice(product.getPrice());
        if (product.getServiceValue() == null) product.setServiceValue("");
        if (product.getPromotionLimit() == null) product.setPromotionLimit(0);
        if (product.getPromotionType() == null) product.setPromotionType((byte) 0);
        if (product.getStatus() == null) product.setStatus((byte) 1);
        if (product.getNewStatus() == null) product.setNewStatus((byte) 0);
        if (product.getRecommendStatus() == null) product.setRecommendStatus((byte) 0);
        if (product.getPreviewStatus() == null) product.setPreviewStatus((byte) 0);
        if (product.getSaleCount() == null) product.setSaleCount(0);
        if (product.getPointsUseLimit() == null) product.setPointsUseLimit(0);
        if (StrUtil.isNotBlank(product.getCover())) {
            product.setEmbedding(vectorUtil.urlToVector(product.getCover()));
        }
        save(product);

        List<Photo> photoList = new ArrayList<>();
        if (CollUtil.isNotEmpty(productDto.getShowPhotoList())) {
            productDto.getShowPhotoList().forEach(photo -> {
                Photo p = new Photo(null, product.getId(), photo, 0, null);
                p.setEmbedding(vectorUtil.urlToVector(photo));
                photoList.add(p);
            });
        }
        if (CollUtil.isNotEmpty(productDto.getDetailPhotoList())) {
            productDto.getDetailPhotoList().forEach(photo -> {
                Photo p = new Photo(null, product.getId(), photo, 1, null);
                p.setEmbedding(vectorUtil.urlToVector(photo));
                photoList.add(p);
            });
        }
        if (CollUtil.isNotEmpty(photoList)) {
            photoService.saveBatch(photoList);
        }

        if (CollUtil.isNotEmpty(productDto.getAttributeValueDTOList())) {
            List<AttributeValue> attributeValueList = BeanUtil.copyToList(productDto.getAttributeValueDTOList(), AttributeValue.class)
                    .stream()
                    .peek(attributeValue -> attributeValue.setProductId(product.getId()))
                    .toList();
            attributeValueService.saveBatch(attributeValueList);
        }

        if (CollUtil.isNotEmpty(productDto.getSkuStockDTOList())) {
            List<SkuStockDto> skuStockDTOList = productDto.getSkuStockDTOList()
                    .stream()
                    .peek(skuStockDto -> skuStockDto.setProductId(product.getId()))
                    .toList();
            pmsFeignService.saveBatch(skuStockDTOList);
        }

        if (CollUtil.isNotEmpty(productDto.getSubjectProductRelationDTOList())) {
            List<SubjectProductRelationDto> subjectProductRelationDTOList = productDto.getSubjectProductRelationDTOList()
                    .stream()
                    .peek(dto -> dto.setProductId(product.getId()))
                    .toList();
            subjectProductRelationService.addBatch(subjectProductRelationDTOList);
        }

        if (CollUtil.isNotEmpty(productDto.getFullReductionDTOList())) {
            List<FullReductionDto> fullReductionDTOList = productDto.getFullReductionDTOList()
                    .stream()
                    .peek(dto -> dto.setProductId(product.getId()))
                    .toList();
            smsFeignService.saveBatchFullReduction(fullReductionDTOList);
        }

        if (CollUtil.isNotEmpty(productDto.getLadderDTOList())) {
            List<LadderDto> ladderDTOList = productDto.getLadderDTOList()
                    .stream()
                    .peek(dto -> dto.setProductId(product.getId()))
                    .toList();
            smsFeignService.saveBatchLadder(ladderDTOList);
        }

        searchFeignService.create(product.getId());

        return Result.success();
    }

    @Override
    @GlobalTransactional
    public Result<Void> modify(ProductDto productDto) {
        Product existing = productDto.getId() != null ? getById(productDto.getId()) : null;
        if (existing == null) {
            return Result.error("商品不存在");
        }
        Product product = BeanUtil.copyProperties(productDto, Product.class);

        if (productDto.getShowPhotoList() != null) {
            photoService.lambdaUpdate()
                    .eq(Photo::getProductId, product.getId())
                    .eq(Photo::getType, 0)
                    .remove();
            if (CollUtil.isNotEmpty(productDto.getShowPhotoList())) {
                photoService.saveBatch(
                        productDto.getShowPhotoList().stream()
                                .map(photo -> {
                                    Photo p = new Photo(null, product.getId(), photo, 0, null);
                                    p.setEmbedding(vectorUtil.urlToVector(photo));
                                    return p;
                                })
                                .toList()
                );
            }
        }

        if (productDto.getDetailPhotoList() != null) {
            photoService.lambdaUpdate()
                    .eq(Photo::getProductId, product.getId())
                    .eq(Photo::getType, 1)
                    .remove();
            if (CollUtil.isNotEmpty(productDto.getDetailPhotoList())) {
                photoService.saveBatch(
                        productDto.getDetailPhotoList().stream()
                                .map(photo -> {
                                    Photo p = new Photo(null, product.getId(), photo, 1, null);
                                    p.setEmbedding(vectorUtil.urlToVector(photo));
                                    return p;
                                })
                                .toList()
                );
            }
        }

        if (productDto.getCategoryId() != null) {
            Category category = categoryService.getById(productDto.getCategoryId());
            if (category == null) {
                return Result.error("商品分类不存在");
            }
            product.setCategoryName(category.getName());
        }
        if (productDto.getBrandId() != null) {
            Brand brand = brandService.getById(productDto.getBrandId());
            if (brand == null) {
                return Result.error("商品品牌不存在");
            }
            product.setBrandName(brand.getName());
        }

        if (StrUtil.isNotBlank(product.getCover())) {
            product.setEmbedding(vectorUtil.urlToVector(product.getCover()));
        }

        boolean updated = updateById(product);
        if (!updated) {
            return Result.error();
        }

        if (productDto.getAttributeValueDTOList() != null) {
            attributeValueService.lambdaUpdate().eq(AttributeValue::getProductId, product.getId()).remove();
            if (CollUtil.isNotEmpty(productDto.getAttributeValueDTOList())) {
                List<AttributeValue> attributeValueList = BeanUtil.copyToList(productDto.getAttributeValueDTOList(), AttributeValue.class)
                        .stream()
                        .peek(attributeValue -> attributeValue.setProductId(product.getId()))
                        .toList();
                attributeValueService.saveBatch(attributeValueList);
            }
        }

        if (productDto.getSkuStockDTOList() != null) {
            pmsFeignService.removeBatchByProductIds(List.of(product.getId()));
            if (CollUtil.isNotEmpty(productDto.getSkuStockDTOList())) {
                List<SkuStockDto> skuStockDTOList = productDto.getSkuStockDTOList()
                        .stream()
                        .peek(skuStockDto -> skuStockDto.setProductId(product.getId()))
                        .toList();
                pmsFeignService.saveBatch(skuStockDTOList);
            }
        }

        if (productDto.getSubjectProductRelationDTOList() != null) {
            subjectProductRelationService.removeBatchByProductIds(List.of(product.getId()));
            if (CollUtil.isNotEmpty(productDto.getSubjectProductRelationDTOList())) {
                List<SubjectProductRelationDto> subjectProductRelationDTOList = productDto.getSubjectProductRelationDTOList()
                        .stream()
                        .peek(dto -> dto.setProductId(product.getId()))
                        .toList();
                subjectProductRelationService.addBatch(subjectProductRelationDTOList);
            }
        }

        if (productDto.getFullReductionDTOList() != null) {
            smsFeignService.removeBatchFullReductionByProductId(List.of(product.getId()));
            if (CollUtil.isNotEmpty(productDto.getFullReductionDTOList())) {
                List<FullReductionDto> fullReductionDTOList = productDto.getFullReductionDTOList()
                        .stream()
                        .peek(dto -> dto.setProductId(product.getId()))
                        .toList();
                smsFeignService.saveBatchFullReduction(fullReductionDTOList);
            }
        }

        if (productDto.getLadderDTOList() != null) {
            smsFeignService.removeBatchLadderByProductIds(List.of(product.getId()));
            if (CollUtil.isNotEmpty(productDto.getLadderDTOList())) {
                List<LadderDto> ladderDTOList = productDto.getLadderDTOList()
                        .stream()
                        .peek(dto -> dto.setProductId(product.getId()))
                        .toList();
                smsFeignService.saveBatchLadder(ladderDTOList);
            }
        }

        searchFeignService.create(product.getId());

        return Result.success();
    }

    @Override
    public ProductDto getDetailById(Long id) {
        Product product = getById(id);
        if (product == null) {
            return null;
        }
        ProductDto productDto = BeanUtil.copyProperties(product, ProductDto.class);

        // 使用CompletableFuture并行执行多个查询，提升性能
        CompletableFuture<List<AttributeValue>> attributeFuture = CompletableFuture.supplyAsync(
                () -> attributeValueService.lambdaQuery().eq(AttributeValue::getProductId, id).list(),
                ioExecutor);
        CompletableFuture<List<String>> showPhotoFuture = CompletableFuture.supplyAsync(
                () -> photoService.lambdaQuery()
                        .eq(Photo::getProductId, product.getId())
                        .eq(Photo::getType, 0)
                        .list()
                        .stream()
                        .map(Photo::getUrl)
                        .toList(),
                ioExecutor);
        CompletableFuture<List<String>> detailPhotoFuture = CompletableFuture.supplyAsync(
                () -> photoService.lambdaQuery()
                        .eq(Photo::getProductId, product.getId())
                        .eq(Photo::getType, 1)
                        .list()
                        .stream()
                        .map(Photo::getUrl)
                        .toList(),
                ioExecutor);
        CompletableFuture<List<SubjectProductRelationDto>> subjectFuture = CompletableFuture.supplyAsync(
                () -> BeanUtil.copyToList(subjectProductRelationService.lambdaQuery()
                        .eq(SubjectProductRelation::getProductId, id)
                        .list(), SubjectProductRelationDto.class),
                ioExecutor);
        CompletableFuture<List<SkuStockDto>> skuStockFuture = CompletableFuture.supplyAsync(
                () -> {
                    List<SkuStockDto> list = pmsFeignService.listByProductId(id).getData();
                    return list != null ? list : List.of();
                },
                ioExecutor);

        Byte promotionType = product.getPromotionType();
        // 根据促销类型异步查询促销数据
        CompletableFuture<List<FullReductionDto>> fullReductionFuture = CompletableFuture.supplyAsync(() -> {
            if (promotionType != null && promotionType == 3) {
                List<FullReductionDto> list = smsFeignService.listFullReductionByProductId(id).getData();
                return list != null ? list : List.of();
            }
            return List.of();
        }, ioExecutor);
        CompletableFuture<List<LadderDto>> ladderFuture = CompletableFuture.supplyAsync(() -> {
            if (promotionType != null && promotionType == 2) {
                List<LadderDto> list = smsFeignService.listLadderByProductId(id).getData();
                return list != null ? list : List.of();
            }
            return List.of();
        }, ioExecutor);

        // 查询商品的攻略封面列表（异步线程内传递 userId，便于 crm 做个性化推荐）
        Long currentUserId = UserHolder.getUserId();
        CompletableFuture<List<String>> strategyCoverFuture = CompletableFuture.supplyAsync(() -> {
            try {
                if (currentUserId != null) {
                    UserHolder.setUserId(currentUserId);
                }
                List<String> covers = crmFeignService.getHotStrategyCoversByProductId(id).getData();
                return covers != null ? covers : List.of();
            } catch (Exception e) {
                log.warn("查询商品攻略封面失败: productId={}, error={}", id, e.getMessage());
                return List.of();
            } finally {
                UserHolder.remove();
            }
        }, ioExecutor);

        // 等待所有异步任务完成
        CompletableFuture.allOf(attributeFuture, showPhotoFuture, detailPhotoFuture,
                subjectFuture, skuStockFuture, fullReductionFuture, ladderFuture, strategyCoverFuture).join();

        // 设置查询结果
        productDto.setAttributeValueDTOList(BeanUtil.copyToList(attributeFuture.join(), AttributeValueDto.class));
        productDto.setShowPhotoList(showPhotoFuture.join());
        productDto.setDetailPhotoList(detailPhotoFuture.join());
        productDto.setSubjectProductRelationDTOList(subjectFuture.join());
        productDto.setSkuStockDTOList(skuStockFuture.join());
        if (promotionType != null && promotionType == 3)
            productDto.setFullReductionDTOList(fullReductionFuture.join());
        if (promotionType != null && promotionType == 2)
            productDto.setLadderDTOList(ladderFuture.join());
        List<Long> productIds = List.of();
        Long userId = UserHolder.getUserId();
        if (userId != null) {
            try {
                List<Long> favorites = crmFeignService.listFavoriteProductIds().getData();
                if (favorites != null) {
                    productIds = favorites;
                }
            } catch (Exception e) {
                log.warn("查询商品收藏状态失败: {}", e.getMessage());
            }
        }
        productDto.setFavouriteStatus(productIds.contains(product.getId()));
        productDto.setStrategyCoverList(strategyCoverFuture.join());

        if (userId != null) {
            String finalProductId = product.getId().toString();
            ioExecutor.execute(() -> {
                try {
                    template.opsForZSet().add(
                            RedisConstant.PRODUCT_HISTORY + userId,
                            finalProductId,
                            LocalDateTime.now().toInstant(ZoneOffset.UTC).toEpochMilli()
                    );
                } catch (Exception e) {
                    log.warn("记录商品浏览历史失败: {}", e.getMessage());
                }
            });
        }

        return productDto;
    }

    @Override
    public Result<String> upload(MultipartFile file) {
        return Result.success(minioUtil.upload(file));
    }

    @Override
    public Result<Void> removeFile(String url) {
        minioUtil.remove(url);
        return Result.success();
    }

    @Override
    public PageResult<Product> pageByPhoto(PhotoSearchQo photoSearchQo) {
        MultipartFile file = photoSearchQo.getFile();
        if (file == null || file.isEmpty()) {
            return new PageResult<>(0L, List.of());
        }

        // 1. 将上传的图片转换为向量（相同图片缓存向量，翻页/切换排序不再重复调用模型）
        String embedding;
        try {
            byte[] bytes = file.getBytes();
            String cacheKey = "pms:photo:vector:" + DigestUtils.md5DigestAsHex(bytes);
            embedding = template.opsForValue().get(cacheKey);
            if (StrUtil.isBlank(embedding)) {
                embedding = vectorUtil.imageToVector(bytes, file.getContentType(), file.getOriginalFilename());
                if (StrUtil.isNotBlank(embedding)) {
                    template.opsForValue().set(cacheKey, embedding, Duration.ofMinutes(30));
                }
            }
        } catch (Exception e) {
            log.warn("读取图片/缓存向量失败，回退直接识别: {}", e.getMessage());
            embedding = vectorUtil.imageToVector(file);
        }
        if (StrUtil.isBlank(embedding)) {
            return new PageResult<>(0L, List.of());
        }

        // 2. 计算分页参数
        long current = photoSearchQo.getCurrent() != null && photoSearchQo.getCurrent() > 0 ? photoSearchQo.getCurrent() : 1L;
        long size = 10L;
        long offset = (current - 1) * size;
        int sort = photoSearchQo.getSort() != null ? photoSearchQo.getSort() : 0;

        // 3. 使用 pgvector 查询相似的商品ID（基于商品封面图向量，支持销量/价格排序，超出相似度阈值的不返回）
        List<Long> productIds = baseMapper.selectSimilarProductIdsByPage(
                embedding, vectorMaxDistance, offset, (int) size, sort);
        if (CollUtil.isEmpty(productIds)) {
            return new PageResult<>(0L, List.of());
        }

        // 4. 按相似度分页顺序返回商品详情
        List<Product> productList = listByIds(productIds);
        java.util.Map<Long, Product> productMap = productList.stream()
                .collect(Collectors.toMap(Product::getId, p -> p, (a, b) -> a));
        List<Product> orderedList = productIds.stream()
                .map(productMap::get)
                .filter(Objects::nonNull)
                .toList();

        // 5. 获取总数
        Long total = baseMapper.countSimilarProducts(embedding, vectorMaxDistance);

        return new PageResult<>(total, orderedList);
    }

    @Override
    public int vectorizePhotos(boolean force) {
        List<Photo> photos = photoService.lambdaQuery()
                .isNull(!force, Photo::getEmbedding)
                .list();
        if (CollUtil.isEmpty(photos)) {
            return 0;
        }

        Map<String, String> urlVectorCache = new java.util.HashMap<>();
        List<Photo> updates = new ArrayList<>();
        for (Photo photo : photos) {
            String url = photo.getUrl();
            if (StrUtil.isBlank(url)) {
                continue;
            }
            if (!urlVectorCache.containsKey(url)) {
                urlVectorCache.put(url, vectorUtil.urlToVector(url));
                if (urlVectorCache.size() % 20 == 0) {
                    log.info("商品图片向量化进度: 已处理 {} 个不重复图片URL", urlVectorCache.size());
                }
            }
            String embedding = urlVectorCache.get(url);
            if (StrUtil.isNotBlank(embedding)) {
                updates.add(new Photo().setId(photo.getId()).setEmbedding(embedding));
            }
        }
        if (CollUtil.isNotEmpty(updates)) {
            photoService.updateBatchById(updates, 100);
        }
        log.info("商品图片向量化完成: 待处理 {} 条，成功更新 {} 条，不重复URL {} 个",
                photos.size(), updates.size(), urlVectorCache.size());
        return updates.size();
    }

    @Override
    public int vectorizeProductCovers(boolean force) {
        List<Product> products = lambdaQuery()
                .isNull(!force, Product::getEmbedding)
                .isNotNull(Product::getCover)
                .ne(Product::getCover, "")
                .list();
        if (CollUtil.isEmpty(products)) {
            return 0;
        }
        Map<String, String> coverVectorCache = new java.util.HashMap<>();
        List<Product> updates = new ArrayList<>();
        for (Product product : products) {
            String cover = product.getCover();
            if (StrUtil.isBlank(cover)) {
                continue;
            }
            if (!coverVectorCache.containsKey(cover)) {
                coverVectorCache.put(cover, vectorUtil.urlToVector(cover));
            }
            String embedding = coverVectorCache.get(cover);
            if (StrUtil.isNotBlank(embedding)) {
                updates.add(new Product().setId(product.getId()).setEmbedding(embedding));
            }
        }
        if (CollUtil.isNotEmpty(updates)) {
            updateBatchById(updates, 100);
        }
        log.info("商品封面向量化完成: 待处理 {} 个，成功更新 {} 个，不重复封面 {} 个",
                products.size(), updates.size(), coverVectorCache.size());
        return updates.size();
    }


    @Override
    public List<Product> getSubjectProductByCategoryId(Long current, Long categoryId, Long subjectId) {
        List<Long> productIds = subjectProductRelationService.listProductIdsBySubjectId(subjectId);
        if (CollUtil.isEmpty(productIds)) {
            return List.of();
        }
        long pageNo = current == null || current < 1 ? 1 : current;
        return lambdaQuery()
                .in(Product::getId, productIds)
                .eq(categoryId != null, Product::getCategoryId, categoryId)
                .eq(Product::getStatus, (byte) 1)
                .page(new Page<>(pageNo, 30))
                .getRecords();
    }

    @Override
    public List<Product> pageByFlash(Long current, Long flashId, Long flashSessionId) {
        long pageNo = current == null || current < 1 ? 1 : current;
        List<Long> productIds = smsFeignService.pageProductIdsByPromotionAndSession(pageNo, flashId, flashSessionId).getData();
        if (CollUtil.isEmpty(productIds)) {
            return new ArrayList<>();
        }
        List<Product> products = listByIds(productIds);
        java.util.Map<Long, Product> productMap = products.stream()
                .collect(Collectors.toMap(Product::getId, p -> p, (a, b) -> a));
        return productIds.stream()
                .map(productMap::get)
                .filter(p -> p != null && Byte.valueOf((byte) 1).equals(p.getStatus()))
                .toList();
    }

    @Override
    public List<ProductHistoryVo> pageHistory(LocalDateTime lastViewTime) {
        Long userId = UserHolder.getUserId();
        if (userId == null) {
            return new ArrayList<>();
        }
        double last = lastViewTime == null ? 0 : lastViewTime.toInstant(ZoneOffset.UTC).toEpochMilli();
        long offset = lastViewTime == null ? 0 : 1;
        Set<ZSetOperations.TypedTuple<String>> typedTuples = template.opsForZSet().reverseRangeByScoreWithScores(
                RedisConstant.PRODUCT_HISTORY + userId,
                last,
                Double.MAX_VALUE,
                offset,
                10
        );

        if (CollUtil.isEmpty(typedTuples))
            return new ArrayList<>();

        List<Long> ids = new ArrayList<>();
        Map<Long, LocalDateTime> timeMap = new java.util.LinkedHashMap<>();
        for (ZSetOperations.TypedTuple<String> typedTuple : typedTuples) {
            if (typedTuple.getValue() == null || typedTuple.getScore() == null) {
                continue;
            }
            Long productId = Long.parseLong(typedTuple.getValue());
            ids.add(productId);
            timeMap.put(productId, LocalDateTime.ofInstant(
                    Instant.ofEpochMilli(typedTuple.getScore().longValue()), ZoneId.ofOffset("UTC", ZoneOffset.UTC)));
        }
        if (ids.isEmpty()) {
            return new ArrayList<>();
        }
        Map<Long, Product> productMap = listByIds(ids).stream()
                .collect(Collectors.toMap(Product::getId, p -> p, (a, b) -> a));
        List<ProductHistoryVo> productHistoryVOS = new ArrayList<>();
        for (Long id : ids) {
            Product product = productMap.get(id);
            if (product == null) {
                continue;
            }
            ProductHistoryVo vo = BeanUtil.copyProperties(product, ProductHistoryVo.class);
            vo.setViewTime(timeMap.get(id));
            productHistoryVOS.add(vo);
        }

        return productHistoryVOS;
    }

    @Override
    public void clearHistory() {
        Long userId = UserHolder.getUserId();
        if (userId == null) {
            return;
        }
        template.delete(RedisConstant.PRODUCT_HISTORY + userId);
    }

    @Override
    public List<Product> pageFavorite(Long current) {
        List<Long> productIds = crmFeignService.listFavoriteProductIds().getData();
        if (CollUtil.isEmpty(productIds))
            return new ArrayList<>();
        long pageNo = current == null || current < 1 ? 1 : current;
        int fromIndex = (int) ((pageNo - 1) * 10);
        if (fromIndex >= productIds.size()) {
            return new ArrayList<>();
        }
        List<Long> pageIds = productIds.subList(fromIndex, Math.min(fromIndex + 10, productIds.size()));
        List<Product> products = listByIds(pageIds);
        Map<Long, Product> productMap = products.stream()
                .collect(Collectors.toMap(Product::getId, p -> p, (a, b) -> a));
        return pageIds.stream().map(productMap::get).filter(Objects::nonNull).toList();
    }
}