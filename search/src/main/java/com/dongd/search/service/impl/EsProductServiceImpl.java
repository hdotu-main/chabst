package com.dongd.search.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import co.elastic.clients.elasticsearch._types.query_dsl.*;
import com.dongd.common.util.PageResult;
import com.dongd.common.util.Result;
import com.dongd.common.util.UserHolder;
import com.dongd.search.mapper.EsProductMapper;
import com.dongd.search.pojo.entity.EsProduct;
import com.dongd.search.pojo.qo.EsProductEasyQo;
import com.dongd.search.pojo.qo.EsProductIntegrativeQo;
import com.dongd.search.pojo.qo.EsProductRecommendQo;
import com.dongd.search.repository.EsProductRepository;
import com.dongd.search.service.EsProductService;
import com.dongd.search.service.ISearchHistoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.elasticsearch.client.elc.ElasticsearchTemplate;
import org.springframework.data.elasticsearch.client.elc.NativeQuery;
import org.springframework.data.elasticsearch.client.elc.NativeQueryBuilder;
import org.springframework.data.elasticsearch.core.SearchHit;
import org.springframework.data.elasticsearch.core.SearchHits;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class EsProductServiceImpl implements EsProductService {

    private final EsProductMapper esProductMapper;
    private final EsProductRepository esProductRepository;
    private final ElasticsearchTemplate elasticsearchTemplate;
    private final ISearchHistoryService searchHistoryService;

    @Override
    public Result<Integer> importAll() {
        List<EsProduct> esProductList = esProductMapper.listAll(null);
        Iterator<EsProduct> iterator = esProductRepository.saveAll(esProductList).iterator();
        int result = 0;
        while (iterator.hasNext()) {
            result++;
            iterator.next();
        }

        return Result.success(result);
    }

    @Override
    public Result<Void> create(Long id) {
        List<EsProduct> esProducts = esProductMapper.listAll(id);
        if (CollUtil.isNotEmpty(esProducts)) {
            EsProduct esProduct = esProducts.get(0);
            esProductRepository.save(esProduct);
            return Result.success();
        }

        return Result.error();
    }

    @Override
    public Result<Void> removeBatchByIds(List<Long> ids) {
        List<EsProduct> esProductList = ids.stream().map(id -> {
                    EsProduct esProduct = new EsProduct();
                    esProduct.setId(id);
                    return esProduct;
                })
                .toList();
        esProductRepository.deleteAll(esProductList);

        return Result.success();
    }

    @Override
    public PageResult<EsProduct> easySearch(EsProductEasyQo esProductEasyQo) {
        // 异步记录搜索历史
        if (StrUtil.isNotEmpty(esProductEasyQo.getKeyword())) {
            recordSearchHistory(esProductEasyQo.getKeyword());
        }

        int pageNo = esProductEasyQo.getCurrent() == null || esProductEasyQo.getCurrent() < 1 ? 1 : esProductEasyQo.getCurrent();
        String keyword = StrUtil.nullToEmpty(esProductEasyQo.getKeyword());
        Page<EsProduct> page;
        if (StrUtil.isBlank(keyword)) {
            page = esProductRepository.findAll(PageRequest.of(pageNo - 1, 10));
        } else {
            page = esProductRepository.findByNameOrSubTitleOrBrandNameOrCategoryName(
                    keyword, keyword, keyword, keyword,
                    PageRequest.of(pageNo - 1, 10)
            );
        }

        return new PageResult<>(page.getTotalElements(), page.getContent());
    }

    @Override
    public PageResult<EsProduct> integrativeSearch(EsProductIntegrativeQo esProductIntegrativeQo) {
        // 异步记录搜索历史
        if (StrUtil.isNotEmpty(esProductIntegrativeQo.getKeyword())) {
            recordSearchHistory(esProductIntegrativeQo.getKeyword());
        }

        NativeQueryBuilder nativeQueryBuilder = new NativeQueryBuilder();

        int pageNo = esProductIntegrativeQo.getCurrent() == null || esProductIntegrativeQo.getCurrent() < 1 ? 1 : esProductIntegrativeQo.getCurrent();
        PageRequest pageRequest = PageRequest.of(pageNo - 1, 10);
        nativeQueryBuilder.withPageable(pageRequest);

        if (esProductIntegrativeQo.getBrandId() != null || esProductIntegrativeQo.getCategoryId() != null) {
            Query boolQuery = QueryBuilders.bool(builder -> {
                        if (esProductIntegrativeQo.getBrandId() != null)
                            builder.must(QueryBuilders.term(b -> b.field("brandId").value(esProductIntegrativeQo.getBrandId())));
                        if (esProductIntegrativeQo.getCategoryId() != null)
                            builder.must(QueryBuilders.term(b -> b.field("categoryId").value(esProductIntegrativeQo.getCategoryId())));
                        return builder;
                    }
            );
            nativeQueryBuilder.withFilter(boolQuery);
        }

        if (StrUtil.isEmpty(esProductIntegrativeQo.getKeyword())) {
            nativeQueryBuilder.withQuery(QueryBuilders.matchAll(m -> m));
        } else {
            List<FunctionScore> functionScoreList = new ArrayList<>();
            functionScoreList.add(new FunctionScore.Builder()
                    .filter(QueryBuilders.match(builder -> builder.field("name").query(esProductIntegrativeQo.getKeyword())))
                    .weight(10.0)
                    .build());
            functionScoreList.add(new FunctionScore.Builder()
                    .filter(QueryBuilders.match(builder -> builder.field("subTitle").query(esProductIntegrativeQo.getKeyword())))
                    .weight(5.0)
                    .build());
            functionScoreList.add(new FunctionScore.Builder()
                    .filter(QueryBuilders.match(builder -> builder.field("brandName").query(esProductIntegrativeQo.getKeyword())))
                    .weight(2.0)
                    .build());
            functionScoreList.add(new FunctionScore.Builder()
                    .filter(QueryBuilders.match(builder -> builder.field("categoryName").query(esProductIntegrativeQo.getKeyword())))
                    .weight(2.0)
                    .build());
            FunctionScoreQuery functionScoreQuery = QueryBuilders.functionScore()
                    .functions(functionScoreList)
                    .scoreMode(FunctionScoreMode.Sum)
                    .minScore(2.0)
                    .build();
            nativeQueryBuilder.withQuery(builder -> builder.functionScore(functionScoreQuery));
        }

        byte sort = esProductIntegrativeQo.getSort() == null ? 0 : esProductIntegrativeQo.getSort();
        switch (sort) {
            case 1 -> nativeQueryBuilder.withSort(Sort.by(Sort.Direction.DESC, "id"));
            case 2 -> nativeQueryBuilder.withSort(Sort.by(Sort.Direction.DESC, "saleCount"));
            case 3 -> nativeQueryBuilder.withSort(Sort.by(Sort.Direction.ASC, "price"));
            case 4 -> nativeQueryBuilder.withSort(Sort.by(Sort.Direction.DESC, "price"));
        }

        nativeQueryBuilder.withSort(Sort.by(Sort.Direction.DESC, "_score"));
        NativeQuery nativeQuery = nativeQueryBuilder.build();
        SearchHits<EsProduct> searchHits = elasticsearchTemplate.search(nativeQuery, EsProduct.class);
        if (searchHits.getTotalHits() <= 0)
            return new PageResult<>();

        return new PageResult<>(searchHits.getTotalHits(), searchHits.getSearchHits().stream().map(SearchHit::getContent).toList());
    }

    @Override
    public PageResult<EsProduct> recommendSearch(EsProductRecommendQo esProductRecommendQo) {
        List<EsProduct> esProductList = esProductMapper.listAll(esProductRecommendQo.getId());

        if (CollUtil.isEmpty(esProductList)) {
            return new PageResult<>();
        }

        EsProduct esProduct = esProductList.get(0);
        String name = esProduct.getName();
        String subTitle = esProduct.getSubTitle();
        Long brandId = esProduct.getBrandId();
        Long categoryId = esProduct.getCategoryId();

        NativeQueryBuilder nativeQueryBuilder = new NativeQueryBuilder();

        int pageNo = esProductRecommendQo.getCurrent() == null || esProductRecommendQo.getCurrent() < 1 ? 1 : esProductRecommendQo.getCurrent();
        PageRequest pageRequest = PageRequest.of(pageNo - 1, 10);
        nativeQueryBuilder.withPageable(pageRequest);
        nativeQueryBuilder.withFilter(QueryBuilders.bool(builder -> builder.mustNot(QueryBuilders.term(b -> b.field("id").value(esProduct.getId())))));
        List<FunctionScore> functionScoreList = new ArrayList<>();
        if (StrUtil.isNotBlank(name)) {
            functionScoreList.add(new FunctionScore.Builder()
                    .filter(QueryBuilders.match(builder -> builder.field("name").query(name)))
                    .weight(8.0)
                    .build());
        }
        if (StrUtil.isNotBlank(subTitle)) {
            functionScoreList.add(new FunctionScore.Builder()
                    .filter(QueryBuilders.match(builder -> builder.field("subTitle").query(subTitle)))
                    .weight(2.0)
                    .build());
        }
        if (brandId != null) {
            functionScoreList.add(new FunctionScore.Builder()
                    .filter(QueryBuilders.term(builder -> builder.field("brandId").value(brandId)))
                    .weight(5.0)
                    .build());
        }
        if (categoryId != null) {
            functionScoreList.add(new FunctionScore.Builder()
                    .filter(QueryBuilders.term(builder -> builder.field("categoryId").value(categoryId)))
                    .weight(3.0)
                    .build());
        }
        FunctionScoreQuery functionScoreQuery = QueryBuilders.functionScore()
                .functions(functionScoreList)
                .scoreMode(FunctionScoreMode.Sum)
                .minScore(2.0)
                .build();

        nativeQueryBuilder.withQuery(builder -> builder.functionScore(functionScoreQuery));
        NativeQuery nativeQuery = nativeQueryBuilder.build();
        SearchHits<EsProduct> searchHits = elasticsearchTemplate.search(nativeQuery, EsProduct.class);

        if (searchHits.getTotalHits() <= 0)
            return new PageResult<>();

        return new PageResult<>(searchHits.getTotalHits(), searchHits.getSearchHits().stream().map(SearchHit::getContent).toList());
    }

    @Override
    public List<String> listAssociation(String keyword) {
        if (StrUtil.isBlank(keyword)) {
            return new ArrayList<>();
        }
        // 使用 MultiSearch 一次性执行多个查询，减少网络往返
        Query nameQuery = QueryBuilders.match(m -> m.field("name").query(keyword));
        Query brandQuery = QueryBuilders.match(m -> m.field("brandName").query(keyword));
        Query categoryQuery = QueryBuilders.match(m -> m.field("categoryName").query(keyword));

        NativeQuery nameNativeQuery = NativeQuery.builder()
                .withQuery(nameQuery)
                .withMaxResults(5)
                .withSort(Sort.by(Sort.Direction.DESC, "_score"))
                .build();

        NativeQuery brandNativeQuery = NativeQuery.builder()
                .withQuery(brandQuery)
                .withMaxResults(5)
                .withSort(Sort.by(Sort.Direction.DESC, "_score"))
                .build();

        NativeQuery categoryNativeQuery = NativeQuery.builder()
                .withQuery(categoryQuery)
                .withMaxResults(5)
                .withSort(Sort.by(Sort.Direction.DESC, "_score"))
                .build();

        // MultiSearch 并行执行
        List<SearchHits<EsProduct>> multiSearchResults = elasticsearchTemplate.multiSearch(
                List.of(nameNativeQuery, brandNativeQuery, categoryNativeQuery),
                EsProduct.class
        );

        List<String> resultList = new ArrayList<>();
        // 商品名结果
        multiSearchResults.get(0).forEach(hit -> resultList.add(hit.getContent().getName() + " (商品)"));
        // 品牌名结果
        multiSearchResults.get(1).forEach(hit -> resultList.add(hit.getContent().getBrandName() + " (品牌)"));
        // 分类名结果
        multiSearchResults.get(2).forEach(hit -> resultList.add(hit.getContent().getCategoryName() + " (分类)"));

        return resultList.stream().distinct().toList();
    }

    @Override
    public Result<Void> removeAll() {
        esProductRepository.deleteAll();
        return Result.success();
    }

    /**
     * 异步记录搜索历史
     *
     * @param keyword 搜索关键词
     */
    public void recordSearchHistory(String keyword) {
        Long userId = UserHolder.getUserId();
        if (userId == null) {
            return;
        }
        try {
            searchHistoryService.addSearchHistoryAsync(userId, keyword);
        } catch (Exception e) {
            // 记录搜索历史失败不影响搜索功能
            // 实际项目中可以使用日志记录
        }
    }
}
