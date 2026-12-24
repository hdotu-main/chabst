package com.dongd.sms.pojo.qo;

import com.dongd.common.pojo.qo.BaseQo;
import com.dongd.common.validator.FlagValidator;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class CouponQo extends BaseQo {

    @Schema(description = "优惠券名称")
    @Size(min = 1, message = "优惠券名称不能为空")
    private String name;

    @FlagValidator(value = {"0", "1", "2", "3"}, message = "优惠券类型错误")
    @Schema(description = "优惠券类型")
    private Byte type;
}
