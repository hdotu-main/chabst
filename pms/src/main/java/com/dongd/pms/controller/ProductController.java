package com.dongd.pms.controller;


import cn.hutool.core.bean.BeanUtil;
import com.dongd.common.pojo.annotation.PublicAccess;
import com.dongd.common.pojo.dto.pms.PhotoSearchQo;
import com.dongd.common.pojo.dto.pms.ProductBasicDto;
import com.dongd.common.pojo.dto.pms.ProductDto;
import com.dongd.common.util.PageResult;
import com.dongd.common.util.Result;
import com.dongd.common.valid.Insert;
import com.dongd.common.valid.Update;
import com.dongd.pms.pojo.entity.Product;
import com.dongd.pms.pojo.qo.ProductQo;
import com.dongd.pms.pojo.qo.ProductRecommendQo;
import com.dongd.pms.pojo.vo.ProductHistoryVo;
import com.dongd.pms.pojo.vo.ProductVo;
import com.dongd.pms.service.IProductService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.NotEmpty;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;
import java.util.Objects;
import java.util.Map;

/**
 * 商品控制器
 * <p>
 * 提供商品的增删改查、图片上传、图片识图、浏览历史等功能
 * </p>
 *
 * @author Ascence
 * @since 2026-01-01
 */
@Tag(name = "商品管理")
@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping("/product")
public class ProductController {

    /**
     * 商品服务接口
     */
    private final IProductService productService;

    /**
     * 根据ID列表查询商品基础信息
     * <p>
     * 批量查询商品的基础信息，不包含详情
     * </p>
     *
     * @param ids 商品ID列表
     * @return 商品基础信息列表
     */
    @PublicAccess
    @GetMapping("/list-basic-by-ids")
    @Operation(summary = "查询商品基础信息")
    public Result<List<ProductBasicDto>> listBasicByIds(@RequestParam @NotEmpty(message = "ids不能为空") List<Long> ids) {
        List<Product> products = productService.listByIds(ids);
        Map<Long, Product> productMap = products.stream()
                .collect(Collectors.toMap(Product::getId, p -> p, (a, b) -> a));
        List<ProductBasicDto> result = ids.stream()
                .map(productMap::get)
                .filter(Objects::nonNull)
                .map(product -> BeanUtil.copyProperties(product, ProductBasicDto.class))
                .toList();
        return Result.success(result);
    }

    /**
     * 根据ID查询商品
     * <p>
     * 查询商品的基础展示信息（用于商品列表展示）
     * </p>
     *
     * @param id 商品ID
     * @return 商品展示信息
     */
    @PublicAccess
    @GetMapping("/get-by-id/{id}")
    @Operation(summary = "查询商品信息")
    public Result<ProductVo> getById(@PathVariable Long id) {
        return Result.success(productService.getBasicById(id));
    }

    /**
     * 根据ID查询商品详情
     * <p>
     * 查询商品的完整详细信息（用于商品详情页）
     * </p>
     *
     * @param id 商品ID
     * @return 商品详情
     */
    @PublicAccess
    @GetMapping("/get-detail-by-id/{id}")
    @Operation(summary = "查询商品详情")
    public Result<ProductDto> getDetailById(@PathVariable Long id) {
        return Result.success(productService.getDetailById(id));
    }

    /**
     * 分页查询商品
     * <p>
     * 根据查询条件分页查询商品列表
     * </p>
     *
     * @param productQo 商品查询条件
     * @return 分页结果
     */
    @PublicAccess
    @GetMapping("/page")
    @Operation(summary = "分页查询商品")
    public Result<PageResult<Product>> page(@Validated ProductQo productQo) {
        return Result.success(productService.pageItem(productQo));
    }

    /**
     * 商品推荐
     * <p>
     * 结合商品推荐/新品/销量标记、用户浏览收藏偏好和每次刷新变化的随机因子进行排序。
     * 同一次刷新内翻页需携带相同 seed，保证结果稳定且不重复；下拉刷新时更换 seed 即可获得新一批推荐。
     * </p>
     *
     * @param recommendQo 推荐查询条件
     * @return 推荐商品分页结果
     */
    @PublicAccess
    @GetMapping("/recommend")
    @Operation(summary = "商品推荐")
    public Result<PageResult<Product>> recommend(@Validated ProductRecommendQo recommendQo) {
        return Result.success(productService.recommend(recommendQo));
    }

    /**
     * 批量删除商品
     * <p>
     * 根据ID列表批量删除商品（管理员操作）
     * </p>
     *
     * @param ids 商品ID列表
     * @return 操作结果
     */
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/remove-batch-by-ids")
    @Operation(summary = "批量删除商品")
    public Result<Void> removeBatchByIds(@RequestBody @NotEmpty(message = "ids不能为空") List<Long> ids) {
        return productService.deleteBatchByIds(ids);
    }

    /**
     * 保存商品
     * <p>
     * 创建新商品（管理员操作）
     * </p>
     *
     * @param productDto 商品数据
     * @return 操作结果
     */
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/save")
    @Operation(summary = "保存商品")
    public Result<Void> save(@RequestBody @Validated(Insert.class) ProductDto productDto) {
        return productService.add(productDto);
    }

    /**
     * 更新商品
     * <p>
     * 根据ID更新商品信息（管理员操作）
     * </p>
     *
     * @param productDto 商品数据
     * @return 操作结果
     */
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/update-by-id")
    @Operation(summary = "更新商品")
    public Result<Void> updateById(@RequestBody @Validated(Update.class) ProductDto productDto) {
        return productService.modify(productDto);
    }

    /**
     * 批量更新商品状态
     * <p>
     * 批量切换商品的上架/下架状态（管理员操作）
     * </p>
     *
     * @param ids 商品ID列表
     * @return 操作结果
     */
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/update-batch-status")
    @Operation(summary = "批量更新商品状态")
    public Result<Void> updateBatchStatus(@RequestBody @NotEmpty(message = "ids不能为空") List<Long> ids) {
        return productService.lambdaUpdate()
                .in(Product::getId, ids)
                .setSql("status = CASE WHEN status = 0 THEN 1 ELSE 0 END")
                .update()
                ? Result.success() : Result.error();
    }

    /**
     * 批量更新商品新品状态
     * <p>
     * 批量切换商品的新品标记（管理员操作）
     * </p>
     *
     * @param ids 商品ID列表
     * @return 操作结果
     */
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/update-batch-new-status")
    @Operation(summary = "批量更新商品新品状态")
    public Result<Void> updateBatchNewStatus(@RequestBody @NotEmpty(message = "ids不能为空") List<Long> ids) {
        return productService.lambdaUpdate()
                .in(Product::getId, ids)
                .setSql("new_status = CASE WHEN new_status = 0 THEN 1 ELSE 0 END")
                .update()
                ? Result.success() : Result.error();
    }

    /**
     * 批量更新商品推荐状态
     * <p>
     * 批量切换商品的推荐标记（管理员操作）
     * </p>
     *
     * @param ids 商品ID列表
     * @return 操作结果
     */
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/update-batch-recommend-status")
    @Operation(summary = "批量更新商品推荐状态")
    public Result<Void> updateBatchRecommendStatus(@RequestBody @NotEmpty(message = "ids不能为空") List<Long> ids) {
        return productService.lambdaUpdate()
                .in(Product::getId, ids)
                .setSql("recommend_status = CASE WHEN recommend_status = 0 THEN 1 ELSE 0 END")
                .update()
                ? Result.success() : Result.error();
    }

    /**
     * 批量更新商品预览状态
     * <p>
     * 批量切换商品的预览标记（管理员操作）
     * </p>
     *
     * @param ids 商品ID列表
     * @return 操作结果
     */
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/update-batch-preview-status")
    @Operation(summary = "批量更新商品预览状态")
    public Result<Void> updateBatchPreviewStatus(@RequestBody @NotEmpty(message = "ids不能为空") List<Long> ids) {
        return productService.lambdaUpdate()
                .in(Product::getId, ids)
                .setSql("preview_status = CASE WHEN preview_status = 0 THEN 1 ELSE 0 END")
                .update()
                ? Result.success() : Result.error();
    }

    /**
     * 上传商品图片
     * <p>
     * 上传商品图片到MinIO对象存储
     * </p>
     *
     * @param file 图片文件
     * @return 图片URL
     */
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    @PostMapping("/upload")
    @Operation(summary = "上传商品图片")
    public Result<String> upload(MultipartFile file) {
        return productService.upload(file);
    }

    /**
     * 删除商品图片
     * <p>
     * 从MinIO删除商品图片
     * </p>
     *
     * @param url 图片URL
     * @return 操作结果
     */
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    @DeleteMapping("/remove-file")
    @Operation(summary = "删除商品图片")
    public Result<Void> removeFile(@RequestParam String url) {
        return productService.removeFile(url);
    }

    /**
     * 根据图片识图分页查询商品
     * <p>
     * 使用向量相似度搜索，根据上传的图片查找相似商品
     * </p>
     *
     * @param photoSearchQo 图片搜索查询条件
     * @return 分页结果
     */
    @PublicAccess
    @PostMapping("/page-by-photo")
    @Operation(summary = "图片识图搜索商品")
    public Result<PageResult<Product>> pageByPhoto(@Validated PhotoSearchQo photoSearchQo) {
        return Result.success(productService.pageByPhoto(photoSearchQo));
    }

    /**
     * 批量将商品图片向量化并写入 photo.embedding
     *
     * @param force 是否强制重新向量化（false 时只处理 embedding 为空的图片）
     * @return 成功更新数量
     */
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/vectorize-photos")
    @Operation(summary = "批量商品图片向量化")
    public Result<Integer> vectorizePhotos(@RequestParam(defaultValue = "false") boolean force) {
        return Result.success(productService.vectorizePhotos(force));
    }

    /**
     * 批量将商品封面图片向量化并写入 product.embedding
     */
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/vectorize-product-covers")
    @Operation(summary = "批量商品封面向量化")
    public Result<Integer> vectorizeProductCovers(@RequestParam(defaultValue = "false") boolean force) {
        return Result.success(productService.vectorizeProductCovers(force));
    }

    /**
     * 根据分类ID和主题ID分页查询专题商品
     * <p>
     * 查询指定分类下、指定主题的商品列表
     * </p>
     *
     * @param current    当前页码
     * @param categoryId 分类ID
     * @param subjectId  主题ID
     * @return 商品列表
     */
    @PublicAccess
    @GetMapping("/page-subject-product-by-category-id")
    @Operation(summary = "查询专题商品")
    public Result<List<Product>> getSubjectProductByCategoryId(Long current, Long categoryId, Long subjectId) {
        return Result.success(productService.getSubjectProductByCategoryId(current, categoryId, subjectId));
    }

    /**
     * 根据秒杀ID和秒杀场次ID分页查询商品
     * <p>
     * 查询指定秒杀活动和场次下的商品列表
     * </p>
     *
     * @param current        当前页码
     * @param flashId        秒杀活动ID
     * @param flashSessionId 秒杀场次ID
     * @return 商品列表
     */
    @PublicAccess
    @GetMapping("/page-by-flash")
    @Operation(summary = "查询秒杀商品")
    public Result<List<Product>> pageByFlash(Long current, Long flashId, Long flashSessionId) {
        return Result.success(productService.pageByFlash(current, flashId, flashSessionId));
    }

    /**
     * 批量更新商品
     * <p>
     * 批量更新商品信息（管理员操作）
     * </p>
     *
     * @param products 商品列表
     * @return 操作结果
     */
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/update-batch")
    @Operation(summary = "批量更新商品")
    public Result<Void> updateBatch(@RequestBody List<Product> products) {
        productService.updateBatchById(products);
        return Result.success();
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/update-batch-sms")
    @Operation(summary = "批量更新商品促销信息（营销服务内部调用）")
    public Result<Void> updateBatchSms(@RequestBody List<com.dongd.common.pojo.dto.pms.ProductSmsDto> list) {
        productService.updateBatchForSms(list);
        return Result.success();
    }

    /**
     * 根据ID列表查询商品重量
     * <p>
     * 用于计算运费时获取商品重量
     * </p>
     *
     * @param ids 商品ID列表
     * @return 重量列表
     */
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/list-weight-by-ids")
    @Operation(summary = "查询商品重量")
    public Result<List<BigDecimal>> listWeightByIds(@RequestParam List<Long> ids) {
        List<Product> products = productService.listByIds(ids);
        Map<Long, Product> productMap = products.stream()
                .collect(Collectors.toMap(Product::getId, p -> p, (a, b) -> a));
        List<BigDecimal> weights = ids.stream()
                .map(id -> {
                    Product product = productMap.get(id);
                    return product != null && product.getWeight() != null ? product.getWeight() : BigDecimal.ZERO;
                })
                .toList();
        return Result.success(weights);
    }

    /**
     * 统计使用指定运费模板的商品数量，用于删除运费模板前的引用校验
     */
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/count-by-freight-id")
    @Operation(summary = "统计运费模板引用数量")
    public Result<Long> countByFreightId(@RequestParam Long freightId) {
        return Result.success(productService.lambdaQuery()
                .eq(Product::getFreightId, freightId)
                .count());
    }

    /**
     * 分页查询商品浏览历史
     * <p>
     * 查询用户最近浏览的商品历史记录
     * </p>
     *
     * @param lastViewTime 上次浏览时间（用于分页）
     * @return 商品历史列表
     */
    @PreAuthorize("hasRole('USER')")
    @GetMapping("/page-history")
    @Operation(summary = "查询商品浏览历史")
    public Result<List<ProductHistoryVo>> pageHistory(LocalDateTime lastViewTime) {
        return Result.success(productService.pageHistory(lastViewTime));
    }

    @PreAuthorize("hasRole('USER')")
    @DeleteMapping("/clear-history")
    @Operation(summary = "清空商品浏览历史")
    public Result<Void> clearHistory() {
        productService.clearHistory();
        return Result.success();
    }

    @PreAuthorize("hasRole('USER')")
    @GetMapping("/page-favorite")
    @Operation(summary = "查询商品收藏")
    public Result<List<Product>> pageFavorite(Long current) {
        return Result.success(productService.pageFavorite(current));
    }
}
