package com.dongd.pms.pojo.entity;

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

/**
 * <p>
 * 商品属性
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
@TableName("attribute")
@Schema(description = "商品属性")
public class Attribute implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "主键id")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "名称")
    private String name;

    @Schema(description = "属性类型 0-规格 1-参数")
    private Byte type;

    @Schema(description = "搜索类型 0-需要 1-不需要")
    private Byte searchType;

    @Schema(description = "可选类型 0-需要 1-不需要")
    private Byte selectType;

    @Schema(description = "可选值 选项用分号隔开")
    private String selectValue;
}
