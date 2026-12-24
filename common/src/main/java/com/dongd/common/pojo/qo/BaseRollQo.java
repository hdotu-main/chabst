package com.dongd.common.pojo.qo;


import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class BaseRollQo {

    @Schema(description = "上次查询到的最后的数据id")
    private Long lastId;

    @Schema(description = "上次查询到的最后的数据字段值")
    private String lastValue;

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

    @JsonIgnore
    @Schema(hidden = true, description = "查询条件")
    private String apply;
}
