package com.dongd.pms.pojo.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * <p>
 * 专题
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
@TableName("subject")
@Schema(description="专题")
public class Subject implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "专题id")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "专题标题")
    private String title;

    @Schema(description = "专题主图")
    private String picture;

    @Schema(description = "专题描述")
    private String description;

    @Schema(description = "关联产品数量")
    private Integer productCount;

    @Schema(description = "专题创建时间")
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
