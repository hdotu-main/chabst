package com.dongd.oms.pojo.vo;

import com.dongd.common.pojo.dto.oms.FreightCalcResult;
import com.dongd.oms.pojo.entity.Order;
import com.dongd.oms.pojo.entity.OrderItem;
import com.dongd.oms.pojo.entity.OrderReturn;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class OrderDetail extends Order {

    @Schema(description = "订单内商品")
    private List<OrderItem> orderItemList;

    @Schema(description = "运费计算明细")
    private FreightCalcResult freightDetailInfo;

    @Schema(description = "订单最新退货信息")
    private OrderReturn orderReturnInfo;
}
