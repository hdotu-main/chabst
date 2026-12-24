package com.dongd.search.pojo.entity;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.elasticsearch.annotations.Document;
import org.springframework.data.elasticsearch.annotations.Field;
import org.springframework.data.elasticsearch.annotations.FieldType;

import java.math.BigDecimal;
import java.util.List;

@Data
@Document(indexName = "es_product")
public class EsProduct {

    @Id
    @Schema(description = "商品id")
    private Long id;

    @Field(type = FieldType.Keyword)
    @Schema(description = "商品编号")
    private String productSn;

    @Schema(description = "商品品牌id")
    private Long brandId;

    @Field(type = FieldType.Keyword)
    @Schema(description = "商品品牌名称")
    private String brandName;

    @Schema(description = "商品分类id")
    private Long categoryId;

    @Field(type = FieldType.Keyword)
    @Schema(description = "商品分类名称")
    private String categoryName;

    @Schema(description = "商品图片")
    private String cover;

    @Schema(description = "商品名称")
    @Field(type = FieldType.Text, analyzer = "ik_max_word")
    private String name;

    @Schema(description = "商品副标题")
    @Field(type = FieldType.Text, analyzer = "ik_max_word")
    private String subTitle;

    @Schema(description = "商品价格")
    private BigDecimal price;

    @Schema(description = "商品销量")
    private Integer saleCount;

    @Schema(description = "新品状态：0-非新品，1-新品")
    private Byte newStatus;

    @Schema(description = "推荐状态：0-不推荐，1-推荐")
    private Byte recommendStatus;

    @Schema(description = "商品促销价格")
    private Byte promotionType;

    @Schema(description = "商品排序")
    private Integer sort;

    @Schema(description = "商品属性值列表")
    private List<EsAttributeValue> attributeValueList;
}
