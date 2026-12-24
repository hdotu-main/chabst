package com.dongd.sms.pojo.qo;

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
public class FlashProductRelationQo extends BaseQo {

    @Schema(description = "秒杀活动id")
    private Long flashPromotionId;

    @Schema(description = "秒杀活动场次id")
    private Long flashPromotionSessionId;
}
