package com.dongd.search.repository;

import com.dongd.search.pojo.entity.EsProduct;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.elasticsearch.repository.ElasticsearchRepository;

public interface EsProductRepository extends ElasticsearchRepository<EsProduct, Long> {

    Page<EsProduct> findByNameOrSubTitleOrBrandNameOrCategoryName(
            String name,
            String subTitle,
            String brandName,
            String categoryName,
            Pageable pageable
    );

    Page<EsProduct> findByName(String name, Pageable pageable);

    Page<EsProduct> findByBrandName(String brandName, Pageable pageable);

    Page<EsProduct> findByCategoryName(String categoryName, Pageable pageable);
}
