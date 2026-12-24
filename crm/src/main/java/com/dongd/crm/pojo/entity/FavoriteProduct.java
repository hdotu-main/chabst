package com.dongd.crm.pojo.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.IdType;
import java.time.LocalDateTime;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;
import java.io.Serializable;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

/**
 * <p>
 * 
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
@TableName("favorite_product")
@Schema(description="")
public class FavoriteProduct implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "收藏id")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "会员id")
    private Long memberId;

    @Schema(description = "商品id")
    private Long productId;

    @Schema(description = "收藏时间")
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;


}
