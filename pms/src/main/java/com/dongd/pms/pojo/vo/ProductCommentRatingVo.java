package com.dongd.pms.pojo.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ProductCommentRatingVo {

    @Schema(description = "均分")
    private Double rating;

    @Schema(description = "评价总数")
    private Integer rateCount;

    @Schema(description = "1星评价数")
    private Integer oneStarCount;

    @Schema(description = "2星评价数")
    private Integer twoStarCount;

    @Schema(description = "3星评价数")
    private Integer threeStarCount;

    @Schema(description = "4星评价数")
    private Integer fourStarCount;

    @Schema(description = "5星评价数")
    private Integer fiveStarCount;
}
