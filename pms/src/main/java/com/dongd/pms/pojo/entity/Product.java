package com.dongd.pms.pojo.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.dongd.pms.handler.PgVectorTypeHandler;
import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * <p>
 * 商品
 * </p>
 *
 * @author Ascence
 * @since 2026-01-01
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("product")
@Schema(description = "商品")
public class Product implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "主键id")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "货号")
    private String productSn;

    @Schema(description = "商品分类id")
    private Long categoryId;

    @Schema(description = "商品分类名称")
    private String categoryName;

    @Schema(description = "商品品牌id")
    private Long brandId;

    @Schema(description = "商品品牌名称")
    private String brandName;

    @Schema(description = "运费模版id")
    private Long freightId;

    @Schema(description = "封面")
    private String cover;

    @JsonIgnore
    @Schema(description = "封面图片向量 embedding (pgvector)", hidden = true)
    @TableField(value = "embedding", typeHandler = PgVectorTypeHandler.class, select = false)
    private String embedding;

    @Schema(description = "商品名称")
    private String name;

    @Schema(description = "商品副标题")
    private String subTitle;

    @Schema(description = "商品描述")
    private String description;

    @Schema(description = "商品状态：0-下架，1-上架")
    private Byte status;

    @Schema(description = "新品状态：0-非新品，1-新品")
    private Byte newStatus;

    @Schema(description = "推荐状态：0-不推荐，1-推荐")
    private Byte recommendStatus;

    @Schema(description = "预告状态：0-不预告，1-预告")
    private Byte previewStatus;

    @Schema(description = "商品价格")
    private BigDecimal price;

    @Schema(description = "商品原价")
    private BigDecimal originalPrice;

    @Schema(description = "商品促销价格")
    private BigDecimal promotionPrice;

    @Schema(description = "商品赠送积分")
    private Integer giftPoint;

    @Schema(description = "商品使用积分上限")
    private Integer pointsUseLimit;

    @Schema(description = "商品销量")
    private Integer saleCount;

    @Schema(description = "商品单位")
    private String unit;

    @Schema(description = "商品重量")
    private BigDecimal weight;

    @Schema(description = "商品服务 服务间用分号隔开")
    private String serviceValue;

    @Schema(description = "商品限购数量 0-不限购")
    private Integer promotionLimit;

    @Schema(description = "商品促销类型：0-无促销，1-促销，2-阶梯，3-满减 4-限时")
    private Byte promotionType;

    @Schema(description = "商品促销开始时间")
    private LocalDateTime promotionStartTime;

    @Schema(description = "商品促销结束时间")
    private LocalDateTime promotionEndTime;

    @Schema(description = "创建时间")
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @Schema(description = "更新时间")
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
