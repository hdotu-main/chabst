package com.dongd.oms.pojo.vo;

import com.dongd.common.pojo.dto.sms.CouponDto;
import com.dongd.common.pojo.dto.crm.MemberAddressDto;
import com.dongd.common.pojo.dto.oms.FreightCalcResult;
import com.dongd.oms.pojo.entity.Cart;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
public class ConfirmOrderVo {

    @Schema(description = "订单总金额")
    private BigDecimal totalAmount;

    @Schema(description = "用户地址列表")
    private List<MemberAddressDto> memberAddressDTOList;

    @Schema(description = "可用优惠券列表")
    private List<CouponDto> couponDTOList;

    @Schema(description = "运费金额")
    private BigDecimal freightAmount;

    @Schema(description = "运费计算明细")
    private FreightCalcResult freightDetail;

    @Schema(description = "支付金额")
    private BigDecimal payAmount;

    @Schema(description = "购物车商品列表")
    private List<Cart> cartItems;

    @Schema(description = "默认收货地址")
    private MemberAddressDto address;

    @Schema(description = "积分")
    private BigDecimal pointes;
}
