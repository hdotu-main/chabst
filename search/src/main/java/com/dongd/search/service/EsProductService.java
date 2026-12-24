package com.dongd.search.service;

import com.dongd.common.util.PageResult;
import com.dongd.common.util.Result;
import com.dongd.search.pojo.entity.EsProduct;
import com.dongd.search.pojo.qo.EsProductEasyQo;
import com.dongd.search.pojo.qo.EsProductIntegrativeQo;
import com.dongd.search.pojo.qo.EsProductRecommendQo;

import java.util.List;

public interface EsProductService {

    Result<Integer> importAll();

    Result<Void> create(Long id);

    Result<Void> removeBatchByIds(List<Long> ids);

    PageResult<EsProduct> easySearch(EsProductEasyQo esProductEasyQo);

    PageResult<EsProduct> integrativeSearch(EsProductIntegrativeQo esProductIntegrativeQo);

    PageResult<EsProduct> recommendSearch(EsProductRecommendQo esProductRecommendQo);

    List<String> listAssociation(String keyword);

    Result<Void> removeAll();
}
