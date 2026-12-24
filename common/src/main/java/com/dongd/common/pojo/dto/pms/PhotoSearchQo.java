package com.dongd.common.pojo.dto.pms;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.springframework.web.multipart.MultipartFile;

@Data
public class PhotoSearchQo {

    @Schema(description = "图片文件")
    private MultipartFile file;

    @NotNull(message = "当前页码不能为空")
    @Schema(description = "当前页码")
    private Long current;

    @NotNull(message = "每页数量不能为空")
    @Schema(description = "排序 0-按销量 1-按价格降序 2-按价格升序")
    private Integer sort;
}
