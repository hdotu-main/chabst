package com.dongd.search.pojo.entity;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.elasticsearch.annotations.Document;
import org.springframework.data.elasticsearch.annotations.Field;
import org.springframework.data.elasticsearch.annotations.FieldType;

@Data
@Document(indexName = "es_strategy")
@NoArgsConstructor
@AllArgsConstructor
public class EsStrategy {

    @Id
    @Schema(description = "主键id")
    private Long id;

    @Schema(description = "会员名称")
    private String memberName;

    @Schema(description = "会员头像")
    private String memberAvatar;

    @Schema(description = "分类ID")
    private Long categoryId;

    @Schema(description = "点赞次数")
    private Long likeCount;

    @Schema(description = "创建时间")
    private java.time.LocalDateTime createTime;

    @Field(type = FieldType.Text, analyzer = "ik_max_word")
    @Schema(description = "标题")
    private String title;

    @Schema(description = "封面")
    private String cover;

    @Field(type = FieldType.Text, analyzer = "ik_max_word")
    @Schema(description = "内容")
    private String content;
}
