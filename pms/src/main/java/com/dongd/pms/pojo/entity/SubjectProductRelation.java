package com.dongd.pms.pojo.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import java.io.Serializable;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

/**
 * <p>
 * 专题商品关系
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
@TableName("subject_product_relation")
@Schema(description="专题商品关系")
public class SubjectProductRelation implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "专题商品关系id")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "专题id")
    private Long subjectId;

    @Schema(description = "商品id")
    private Long productId;


}
