package com.dongd.search.repository;

import com.dongd.search.pojo.entity.EsMember;
import org.springframework.data.elasticsearch.repository.ElasticsearchRepository;

public interface EsMemberRepository extends ElasticsearchRepository<EsMember, Long> {
}
