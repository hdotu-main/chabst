package com.dongd.pms.pojo.qo;

import com.dongd.common.pojo.qo.BaseQo;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class CategoryQo extends BaseQo {

    @Schema(description = "父级Id")
    private Long parentId;
}
