package com.dongd.search.service.impl;

import cn.hutool.core.bean.BeanUtil;
import co.elastic.clients.elasticsearch._types.query_dsl.*;
import com.dongd.common.pojo.dto.crm.StrategySearchDto;
import com.dongd.common.util.Result;
import com.dongd.search.feign.CrmFeignService;
import com.dongd.search.pojo.entity.EsStrategy;
import com.dongd.search.pojo.qo.EsStrategyQo;
import com.dongd.search.repository.EsStrategyRepository;
import com.dongd.search.service.EsStrategyService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.elasticsearch.client.elc.ElasticsearchTemplate;
import org.springframework.data.elasticsearch.client.elc.NativeQueryBuilder;
import org.springframework.data.elasticsearch.core.SearchHit;
import org.springframework.data.elasticsearch.core.SearchHits;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class EsStrategyServiceImpl implements EsStrategyService {

    private final EsStrategyRepository esStrategyRepository;
    private final CrmFeignService crmFeignService;
    private final ElasticsearchTemplate template;

    @Override
    public Result<Void> importAll() {
        List<StrategySearchDto> dtoList = crmFeignService.listAll().getData();
        if (dtoList == null || dtoList.isEmpty())
            return Result.error("暂无攻略数据");

        List<EsStrategy> esStrategyList = dtoList.stream().map(dto -> BeanUtil.copyProperties(dto, EsStrategy.class)).toList();

        esStrategyRepository.saveAll(esStrategyList);
        return Result.success();
    }

    @Override
    public Result<Void> createStrategy(Long id) {
        StrategySearchDto dto = crmFeignService.getOne(id).getData();
        if (dto == null)
            return Result.error();

        EsStrategy esStrategy = BeanUtil.copyProperties(dto, EsStrategy.class);
        esStrategyRepository.save(esStrategy);
        return Result.success();
    }

    @Override
    public Result<Void> removeByIds(List<Long> ids) {
        List<EsStrategy> esStrategyList = ids.stream().map(id -> {
                    EsStrategy esStrategy = new EsStrategy();
                    esStrategy.setId(id);
                    return esStrategy;
                })
                .toList();
        esStrategyRepository.deleteAll(esStrategyList);
        return Result.success();
    }

    @Override
    public Result<List<EsStrategy>> search(EsStrategyQo esStrategyQo) {
        NativeQueryBuilder nativeQueryBuilder = new NativeQueryBuilder();

        int pageNo = esStrategyQo.getCurrent() == null || esStrategyQo.getCurrent() < 1 ? 1 : esStrategyQo.getCurrent();
        int pageSize = esStrategyQo.getSize() == null || esStrategyQo.getSize() < 1 ? 10 : Math.min(esStrategyQo.getSize(), 50);
        PageRequest pageRequest = PageRequest.of(pageNo - 1, pageSize);
        nativeQueryBuilder.withPageable(pageRequest);

        String keyword = esStrategyQo.getKeyword() == null ? "" : esStrategyQo.getKeyword().trim();
        if (keyword.isEmpty()) {
            return Result.success(new ArrayList<>());
        }

        if (esStrategyQo.getCategoryId() != null) {
            Query categoryQuery = QueryBuilders.bool(builder ->
                    builder.must(QueryBuilders.term(b -> b.field("categoryId").value(esStrategyQo.getCategoryId())))
            );
            nativeQueryBuilder.withFilter(categoryQuery);
        }

        // 分词匹配负责相关度排序；通配符兜底单字、词中片段（如“热辐”“辐”）也能命中
        String wildcardKeyword = "*" + keyword
                .replace("\\", "\\\\")
                .replace("*", "\\*")
                .replace("?", "\\?") + "*";
        Query searchQuery = QueryBuilders.bool(builder -> builder
                .should(QueryBuilders.match(m -> m.field("title").query(keyword).boost(3.0f)))
                .should(QueryBuilders.match(m -> m.field("content").query(keyword)))
                .should(QueryBuilders.wildcard(w -> w.field("title").value(wildcardKeyword).boost(1.0f)))
                .should(QueryBuilders.wildcard(w -> w.field("content").value(wildcardKeyword).boost(0.5f)))
                .minimumShouldMatch("1"));
        nativeQueryBuilder.withQuery(searchQuery);

        SearchHits<EsStrategy> searchHits = template.search(nativeQueryBuilder.build(), EsStrategy.class);
        if (searchHits.isEmpty())
            return Result.success(new ArrayList<>());

        return Result.success(searchHits.getSearchHits().stream().map(SearchHit::getContent).toList());
    }

    @Override
    public Result<Void> removeAll() {
        esStrategyRepository.deleteAll();
        return Result.success();
    }
}
