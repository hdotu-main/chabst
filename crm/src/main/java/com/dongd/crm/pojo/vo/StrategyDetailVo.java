package com.dongd.crm.pojo.vo;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class StrategyDetailVo {

    private Long id;

    private Long memberId;

    private String memberName;

    private String avatar;

    private Long categoryId;

    private String categoryName;

    private String title;

    private String content;

    private Long topicId;

    private String topicName;

    private Long productId;

    private String productName;

    private String productImage;

    private Byte status;

    /** 违规原因 0:标题违规 1:封面/图片违规 2:正文违规 */
    private Integer violationReason;

    private Long likeCount;

    private Long commentCount;

    private Long favoriteCount;

    private LocalDateTime createTime;

    private List<String> pictures;

    private Boolean isFollow;

    private Boolean isFan;

    private Boolean isLike;

    private Boolean isFavorite;

    @JsonIgnore
    private String picSequence;
}
