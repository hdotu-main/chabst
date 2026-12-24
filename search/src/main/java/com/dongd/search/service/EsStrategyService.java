package com.dongd.search.service;

import com.dongd.common.util.Result;
import com.dongd.search.pojo.entity.EsStrategy;
import com.dongd.search.pojo.qo.EsStrategyQo;

import java.util.List;

public interface EsStrategyService {

    Result<Void> importAll();

    Result<Void> createStrategy(Long id);

    Result<Void> removeByIds(List<Long> ids);

    Result<List<EsStrategy>> search(EsStrategyQo esStrategyQo);

    Result<Void> removeAll();
}
