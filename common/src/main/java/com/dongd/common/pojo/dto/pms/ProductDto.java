package com.dongd.common.pojo.dto.pms;

import com.dongd.common.pojo.dto.sms.FullReductionDto;
import com.dongd.common.pojo.dto.sms.LadderDto;
import com.dongd.common.valid.Insert;
import com.dongd.common.valid.Update;
import com.dongd.common.validator.FlagValidator;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Null;
import jakarta.validation.groups.ConvertGroup;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ProductDto {

    @Schema(description = "主键id")
    @Null(message = "id必须为空", groups = Insert.class)
    @NotNull(message = "id必须不为空", groups = Update.class)
    private Long id;

    @Schema(description = "商品编号")
    @NotEmpty(message = "商品编号不能为空", groups = Insert.class)
    private String productSn;

    @Schema(description = "商品分类id")
    @NotNull(message = "商品分类id必须不为空", groups = Insert.class)
    private Long categoryId;

    @Schema(description = "商品品牌id")
    @NotNull(message = "商品品牌id必须不为空", groups = Insert.class)
    private Long brandId;

    @Schema(description = "运费模版id")
    @NotNull(message = "运费模版id必须不为空", groups = Insert.class)
    private Long freightId;

    @Schema(description = "商品封面")
    @NotEmpty(message = "商品封面不能为空", groups = Insert.class)
    private String cover;

    @Schema(description = "商品名称")
    @NotEmpty(message = "商品名称不能为空", groups = Insert.class)
    private String name;

    @Schema(description = "商品副标题")
    private String subTitle;

    @Schema(description = "商品描述")
    private String description;

    @Schema(description = "商品状态：0-下架，1-上架")
    @FlagValidator(value = {"0", "1"}, message = "商品状态只能为0或1")
    private Byte status;

    @Schema(description = "新品状态：0-非新品，1-新品")
    @FlagValidator(value = {"0", "1"}, message = "新品状态只能为0或1")
    private Byte newStatus;

    @Schema(description = "推荐状态：0-不推荐，1-推荐")
    @FlagValidator(value = {"0", "1"}, message = "推荐状态只能为0或1")
    private Byte recommendStatus;

    @Schema(description = "预告状态：0-不预告，1-预告")
    @FlagValidator(value = {"0", "1"}, message = "预告状态只能为0或1")
    private Byte previewStatus;

    @Schema(description = "商品价格")
    @NotNull(message = "商品价格必须不为空", groups = Insert.class)
    private BigDecimal price;

    @Schema(description = "商品原价")
    @NotNull(message = "商品原价必须不为空", groups = Insert.class)
    private BigDecimal originalPrice;

    @Schema(description = "商品促销价格")
    private BigDecimal promotionPrice;

    @Schema(description = "商品赠送积分")
    @NotNull(message = "商品赠送积分必须不为空", groups = Insert.class)
    private Integer giftPoint;

    @Schema(description = "积分使用限制")
    @FlagValidator(value = {"0", "1"}, message = "积分使用限制只能为0或1")
    private Integer pointsUseLimit;

    @Schema(description = "商品单位")
    @NotEmpty(message = "商品单位不能为空", groups = Insert.class)
    private String unit;

    @Schema(description = "商品重量")
    @NotNull(message = "商品重量必须不为空", groups = Insert.class)
    @jakarta.validation.constraints.DecimalMin(value = "0", message = "商品重量不能小于0", groups = {Insert.class, Update.class})
    private BigDecimal weight;

    @Schema(description = "商品服务 1-7天无理由 2-急速退款 3-包邮 用分号隔开")
    private String serviceValue;

    @Schema(description = "商品限购数量")
    private Integer promotionLimit;

    @Schema(description = "商品促销类型：0-无促销，1-促销，2-阶梯，3-满减 4-限时")
    @FlagValidator(value = {"0", "1", "2", "3", "4"}, message = "商品促销类型只能为0或1或2或3或4")
    private Byte promotionType;

    @Schema(description = "商品促销开始时间")
    private LocalDateTime promotionStartTime;

    @Schema(description = "商品促销结束时间")
    private LocalDateTime promotionEndTime;

    @Schema(description = "商品图片")
    @NotEmpty(message = "商品图片不能为空", groups = Insert.class)
    private List<String> showPhotoList;

    @Schema(description = "商品详情图片")
    @NotEmpty(message = "商品详情图片不能为空", groups = Insert.class)
    private List<String> detailPhotoList;

    @Valid
    @ConvertGroup(from = Insert.class, to = Insert.class)
    @ConvertGroup(from = Update.class, to = Update.class)
    @NotEmpty(message = "商品属性不能为空", groups = Insert.class)
    private List<AttributeValueDto> attributeValueDTOList;

    @Valid
    @ConvertGroup(from = Insert.class, to = Insert.class)
    @ConvertGroup(from = Update.class, to = Update.class)
    @NotEmpty(message = "商品sku不能为空", groups = Insert.class)
    private List<SkuStockDto> skuStockDTOList;

    @Valid
    @ConvertGroup(from = Insert.class, to = Insert.class)
    @ConvertGroup(from = Update.class, to = Update.class)
    private List<SubjectProductRelationDto> subjectProductRelationDTOList;

    @Valid
    @ConvertGroup(from = Insert.class, to = Insert.class)
    @ConvertGroup(from = Update.class, to = Update.class)
    private List<FullReductionDto> fullReductionDTOList;

    @Valid
    @ConvertGroup(from = Insert.class, to = Insert.class)
    @ConvertGroup(from = Update.class, to = Update.class)
    private List<LadderDto> ladderDTOList;

    @Schema(description = "商品攻略封面列表（按热度排序，最多9条）")
    private List<String> strategyCoverList;

    @Schema(description = "商品收藏状态：false-未收藏，true-已收藏")
    private Boolean favouriteStatus;
}
