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
@Document(indexName = "es_member")
@NoArgsConstructor
@AllArgsConstructor
public class EsMember {

    @Id
    @Schema(description = "用户id")
    private Long id;

    @Field(type = FieldType.Text, analyzer = "ik_max_word")
    @Schema(description = "昵称")
    private String nickname;

    @Schema(description = "头像")
    private String avatar;

    @Schema(description = "点赞数")
    private Integer likeCount;

    @Schema(description = "攻略文章数")
    private Integer strategyCount;

    @Schema(description = "粉丝数")
    private Integer fanCount;
}
