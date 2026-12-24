package com.dongd.search.pojo.entity;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.springframework.data.elasticsearch.annotations.Document;

@Data
@Document(indexName = "es_attribute_value")
public class EsAttributeValue {

    @Schema(description = "主键id")
    private Long id;

    @Schema(description = "商品id")
    private Long productId;

    @Schema(description = "商品属性id")
    private Long attributeId;

    @Schema(description = "商品属性名称")
    private String attributeName;

    @Schema(description = "属性值")
    private String attributeValue;
}
