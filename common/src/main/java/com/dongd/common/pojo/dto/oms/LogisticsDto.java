package com.dongd.common.pojo.dto.oms;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
public class LogisticsDto {

    @Schema(description = "订单id")
    private Long orderId;

    @Schema(description = "订单编号")
    private String orderSn;

    @Schema(description = "物流公司")
    private String deliveryCompany;

    @Schema(description = "物流单号")
    private String deliverySn;

    @Schema(description = "发货时间")
    private LocalDateTime deliveryTime;

    @Schema(description = "签收时间")
    private LocalDateTime receiveTime;

    @Schema(description = "物流轨迹")
    private List<Trace> traces = new ArrayList<>();

    @Data
    public static class Trace {

        @Schema(description = "时间")
        private LocalDateTime time;

        @Schema(description = "状态描述")
        private String content;

        public Trace() {
        }

        public Trace(LocalDateTime time, String content) {
            this.time = time;
            this.content = content;
        }
    }
}
