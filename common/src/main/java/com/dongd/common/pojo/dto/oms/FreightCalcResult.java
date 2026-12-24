package com.dongd.common.pojo.dto.oms;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Data
public class FreightCalcResult implements Serializable {

    @Schema(description = "运费总额")
    private BigDecimal totalAmount = BigDecimal.ZERO;

    @Schema(description = "是否已全部免邮")
    private Boolean freeShipping = false;

    @Schema(description = "距离最近免邮门槛还差多少金额，null 表示无满额包邮活动")
    private BigDecimal nextFreeThreshold;

    @Schema(description = "运费明细（按运费模板合并）")
    private List<FreightItemDetail> items = new ArrayList<>();

    @Data
    public static class FreightItemDetail implements Serializable {

        @Schema(description = "运费模板id")
        private Long freightId;

        @Schema(description = "运费模板名称")
        private String templateName;

        @Schema(description = "计费重量（kg）")
        private BigDecimal weight;

        @Schema(description = "商品件数")
        private Integer quantity;

        @Schema(description = "首费")
        private BigDecimal firstFee;

        @Schema(description = "续费")
        private BigDecimal continueFee;

        @Schema(description = "续费次数")
        private Integer continueUnits;

        @Schema(description = "地区加价")
        private BigDecimal regionAddFee;

        @Schema(description = "本模板运费")
        private BigDecimal amount;

        @Schema(description = "是否免邮")
        private Boolean freeShipping;

        @Schema(description = "免邮门槛")
        private BigDecimal freeThreshold;

        @Schema(description = "满件免邮数量")
        private Integer freeQuantity;

        @Schema(description = "计费方式：0-按重量 1-按件数")
        private Byte chargeType;
    }
}
