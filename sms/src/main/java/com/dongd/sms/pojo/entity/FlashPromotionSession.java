package com.dongd.sms.pojo.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.sql.Time;
import java.time.LocalDateTime;

/**
 * <p>
 * 秒杀活动场次表
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("flash_promotion_session")
@Schema(description="秒杀活动场次表")
public class FlashPromotionSession implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "主键id")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "场次名称")
    private String name;

    @Schema(description = "场次状态 0-禁用 1-启用")
    private Byte status;

    @Schema(description = "开始时间")
    private Time startTime;

    @Schema(description = "结束时间")
    private Time endTime;

    @Schema(description = "创建时间")
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
