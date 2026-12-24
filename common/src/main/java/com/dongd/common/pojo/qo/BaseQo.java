package com.dongd.common.pojo.qo;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "基础查询对象")
public class BaseQo {

    @Schema(description = "当前页")
    private Long current;

    @Schema(description = "每页数量")
    private Long size;

    @Schema(description = "排序字段")
    private String order;

    @Schema(description = "排序方式 true:asc false:desc")
    private Boolean ascStatus;

    @JsonIgnore
    @Schema(hidden = true, description = "排序方式字符串")
    private String sort;

    @JsonIgnore
    @Schema(hidden = true, description = "排序条件")
    private String last;
}
