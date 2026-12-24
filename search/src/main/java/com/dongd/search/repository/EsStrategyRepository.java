package com.dongd.search.repository;

import com.dongd.search.pojo.entity.EsStrategy;
import org.springframework.data.elasticsearch.repository.ElasticsearchRepository;

public interface EsStrategyRepository extends ElasticsearchRepository<EsStrategy, Long> {
}
