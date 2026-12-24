package com.dongd.pms.pojo.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.dongd.pms.handler.PgVectorTypeHandler;
import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.io.Serializable;

/**
 * <p>
 * 图片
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
@TableName(value = "photo", autoResultMap = true)
@Schema(description = "图片")
public class Photo implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "主键id")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "商品id")
    private Long productId;

    @Schema(description = "图片地址")
    private String url;

    @Schema(description = "图片类型 0-展示图片 1-详情图片")
    private Integer type;

    @JsonIgnore
    @Schema(description = "图片向量 embedding (pgvector)", hidden = true)
    @TableField(value = "embedding", typeHandler = PgVectorTypeHandler.class, select = false)
    private String embedding;
}
