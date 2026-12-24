package com.dongd.sms.pojo.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * <p>
 * 秒杀商品关联
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("flash_product_relation")
@Schema(description="秒杀商品关联")
public class FlashProductRelation implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "主键id")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "秒杀活动id")
    private Long flashPromotionId;

    @Schema(description = "秒杀场次id")
    private Long flashPromotionSessionId;

    @Schema(description = "商品id")
    private Long productId;

    @Schema(description = "秒杀价格")
    private BigDecimal flashPromotionPrice;

    @Schema(description = "限购数量")
    private Integer flashPromotionLimit;

}
