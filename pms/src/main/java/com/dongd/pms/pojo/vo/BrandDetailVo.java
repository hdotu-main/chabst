package com.dongd.pms.pojo.vo;

import com.dongd.pms.pojo.entity.Brand;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class BrandDetailVo extends Brand {

    @Schema(description = "是否关注")
    private Boolean followStatus;
}
