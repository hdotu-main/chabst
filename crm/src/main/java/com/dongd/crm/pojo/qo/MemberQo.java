package com.dongd.crm.pojo.qo;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

@Data
public class MemberQo {

    @NotNull
    @Schema(description = "页码")
    private Long current;

    @Schema(description = "昵称")
    private String nickname;

    @Schema(description = "最小粉丝数")
    private Long fanCountStart;

    @Schema(description = "最大粉丝数")
    private Long fanCountEnd;

    @Schema(description = "是否正序")
    private Boolean isAsc;

    @DateTimeFormat(pattern = "yyyy-MM-dd")
    @Schema(description = "账号创建时间最小值")
    private LocalDate start;

    @DateTimeFormat(pattern = "yyyy-MM-dd")
    @Schema(description = "账号创建时间最大值")
    private LocalDate end;
}
