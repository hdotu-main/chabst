package com.dongd.sms.pojo.qo;

import com.dongd.common.pojo.qo.BaseQo;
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
public class FlashPromotionQo extends BaseQo {

    @Schema(description = "活动标题")
    @Size(min = 1, message = "活动标题不能为空")
    private String title;
}
