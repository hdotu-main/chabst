package com.dongd.common.pojo.dto.sms;

import com.dongd.common.valid.Insert;
import com.dongd.common.valid.Update;
import com.dongd.common.validator.FlagValidator;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Null;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CouponDto {

    @Schema(description = "主键id")
    @Null(message = "id必须为空", groups = Insert.class)
    @NotNull(message = "id不能为空", groups = Update.class)
    private Long id;

    @Schema(description = "优惠券名称")
    @NotEmpty(message = "优惠券名称不能为空", groups = Insert.class)
    @Size(min = 1, groups = Update.class, message = "优惠券名称长度不能小于1")
    private String name;

    @Schema(description = "优惠券类型 0-全场赠券 1-会员赠券 2-购物赠券 3-注册赠券")
    @FlagValidator(value = {"0", "1", "2", "3"}, message = "优惠券类型不合法")
    @NotNull(message = "优惠券类型不能为空", groups = Insert.class)
    private Byte type;

    @Schema(description = "优惠券数量")
    @NotNull(message = "优惠券数量不能为空", groups = Insert.class)
    private Integer count;

    @Schema(description = "优惠券面额")
    @NotNull(message = "优惠券面额不能为空", groups = Insert.class)
    private BigDecimal amount;

    @Schema(description = "领取限制")
    @NotNull(message = "领取限制不能为空", groups = Insert.class)
    private Integer collectLimit;

    @Schema(description = "使用范围 0-全场 1-指定分类 2-指定商品")
    @FlagValidator(value = {"0", "1", "2"}, message = "使用范围不合法")
    @NotNull(message = "使用范围不能为空", groups = Insert.class)
    private Byte useScope;

    @Schema(description = "使用门槛金额")
    @NotNull(message = "使用门槛金额不能为空", groups = Insert.class)
    private BigDecimal useThreshold;

    @Schema(description = "已发布数量")
    @NotNull(message = "已发布数量不能为空", groups = Insert.class)
    private Integer publishedCount;

    @Schema(description = "领取时间")
    @NotNull(message = "领取时间不能为空", groups = Insert.class)
    private LocalDateTime collectTime;

    @Schema(description = "开始时间")
    @NotNull(message = "开始时间不能为空", groups = Insert.class)
    private LocalDateTime beginTime;

    @Schema(description = "结束时间")
    @NotNull(message = "结束时间不能为空", groups = Insert.class)
    private LocalDateTime endTime;

    @Schema(description = "优惠券和商品分类关系集合")
    private List<Long> categoryIds;

    @Schema(description = "优惠券和商品关系集合")
    private List<Long> productIds;
}
