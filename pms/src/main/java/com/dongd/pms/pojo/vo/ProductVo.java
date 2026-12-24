package com.dongd.pms.pojo.vo;

import com.dongd.pms.pojo.entity.Product;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class ProductVo extends Product {

    @Schema(description = "父级分类id")
    private Long parentCategoryId;

    @Schema(description = "展示图片")
    private List<String> showImages;

    @Schema(description = "详情图片")
    private List<String> detailImages;
}
