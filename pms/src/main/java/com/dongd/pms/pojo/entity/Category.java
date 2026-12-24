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
 * 商品分类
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
@TableName("category")
@Schema(description="商品分类")
public class Category implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "主键id")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "父级id")
    private Long parentId;

    @Schema(description = "三级分类 1,2,3")
    private Integer level;

    @Schema(description = "名称")
    private String name;

    @Schema(description = "商品单位")
    private String productUnit;

    @Schema(description = "商品数量")
    private Integer productCount;

    @Schema(description = "导航状态 0-不显示 1-显示")
    private Byte navigationStatus;

    @Schema(description = "显示状态 0-不显示 1-显示")
    private Byte status;

    @Schema(description = "图标")
    private String icon;
}
