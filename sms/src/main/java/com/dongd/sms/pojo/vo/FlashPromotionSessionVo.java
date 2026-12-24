package com.dongd.sms.pojo.vo;

import com.dongd.sms.pojo.entity.FlashPromotionSession;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class FlashPromotionSessionVo extends FlashPromotionSession {

    @Schema(description = "商品限购数量")
    private Integer productLimit;
}
