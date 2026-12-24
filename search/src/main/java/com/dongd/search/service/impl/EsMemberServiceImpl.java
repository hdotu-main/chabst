package com.dongd.search.service.impl;

import cn.hutool.core.bean.BeanUtil;
import co.elastic.clients.elasticsearch._types.query_dsl.FunctionScore;
import co.elastic.clients.elasticsearch._types.query_dsl.FunctionScoreMode;
import co.elastic.clients.elasticsearch._types.query_dsl.FunctionScoreQuery;
import co.elastic.clients.elasticsearch._types.query_dsl.QueryBuilders;
import com.dongd.common.util.Result;
import com.dongd.search.feign.CrmFeignService;
import com.dongd.search.pojo.entity.EsMember;
import com.dongd.search.pojo.qo.EsMemberQo;
import com.dongd.search.repository.EsMemberRepository;
import com.dongd.search.service.EsMemberService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.elasticsearch.client.elc.ElasticsearchTemplate;
import org.springframework.data.elasticsearch.client.elc.NativeQueryBuilder;
import org.springframework.data.elasticsearch.core.SearchHit;
import org.springframework.data.elasticsearch.core.SearchHits;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class EsMemberServiceImpl implements EsMemberService {

    private final EsMemberRepository esMemberRepository;
    private final CrmFeignService crmFeignService;
    private final ElasticsearchTemplate template;

    @Override
    public Result<Void> importAll() {
        List<EsMember> esMembers = BeanUtil.copyToList(crmFeignService.listAllMembers().getData(), EsMember.class);
        if (esMembers.isEmpty())
            return Result.error("暂无会员数据");
        esMemberRepository.saveAll(esMembers);
        return Result.success();
    }

    @Override
    public Result<Void> create(Long id) {
        EsMember esMember = BeanUtil.copyProperties(crmFeignService.getOneById(id).getData(), EsMember.class);
        if (esMember == null)
            return Result.error();
        esMemberRepository.save(esMember);
        return Result.success();
    }

    @Override
    public Result<Void> removeByIds(List<Long> ids) {
        List<EsMember> esMemberList = ids.stream().map(id -> {
                    EsMember esMember = new EsMember();
                    esMember.setId(id);
                    return esMember;
                })
                .toList();
        esMemberRepository.deleteAll(esMemberList);
        return Result.success();
    }

    @Override
    public List<EsMember> search(EsMemberQo esMemberQo) {
        NativeQueryBuilder nativeQueryBuilder = new NativeQueryBuilder();

        int pageNo = esMemberQo.getCurrent() == null || esMemberQo.getCurrent() < 1 ? 1 : esMemberQo.getCurrent();
        PageRequest pageRequest = PageRequest.of(pageNo - 1, 10);
        nativeQueryBuilder.withPageable(pageRequest);

        List<FunctionScore> functionScoreList = new ArrayList<>();
        functionScoreList.add(new FunctionScore.Builder()
                .filter(QueryBuilders.match(builder -> builder.field("nickname").query(esMemberQo.getKeyword())))
                .weight(10.0)
                .build()
        );
        FunctionScoreQuery functionScoreQuery = QueryBuilders.functionScore()
                .query(QueryBuilders.matchAll(m -> m))
                .functions(functionScoreList)
                .scoreMode(FunctionScoreMode.Sum)
                .minScore(5.0)
                .build();
        nativeQueryBuilder.withQuery(builder -> builder.functionScore(functionScoreQuery));

        int sort = esMemberQo.getSort() == null ? 0 : esMemberQo.getSort();
        switch (sort) {
            case 0 -> nativeQueryBuilder.withSort(Sort.by(Sort.Direction.DESC, "fanCount"));
            case 1 -> nativeQueryBuilder.withSort(Sort.by(Sort.Direction.DESC, "likeCount"));
            case 2 -> nativeQueryBuilder.withSort(Sort.by(Sort.Direction.DESC, "strategyCount"));
            default -> {
            }
        }

        SearchHits<EsMember> searchHits = template.search(nativeQueryBuilder.build(), EsMember.class);
        if (searchHits.isEmpty())
            return new ArrayList<>();

        return searchHits.getSearchHits().stream().map(SearchHit::getContent).toList();
    }

    @Override
    public Result<Void> removeAll() {
        esMemberRepository.deleteAll();
        return Result.success();
    }
}
