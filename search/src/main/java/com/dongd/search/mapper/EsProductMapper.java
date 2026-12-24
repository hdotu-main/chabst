package com.dongd.search.mapper;

import com.dongd.search.pojo.entity.EsProduct;

import java.util.List;

public interface EsProductMapper {

    List<EsProduct> listAll(Long id);
}
