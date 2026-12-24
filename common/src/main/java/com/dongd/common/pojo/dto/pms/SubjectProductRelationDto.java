package com.dongd.common.pojo.dto.pms;

import com.dongd.common.valid.Insert;
import com.dongd.common.valid.Update;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Null;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SubjectProductRelationDto {

    @Schema(description = "专题商品关系id")
    @Null(message = "id必须为空", groups = Insert.class)
    @NotNull(message = "id不能为空", groups = Update.class)
    private Long id;

    @Schema(description = "专题id")
    @NotNull(message = "专题id不能为空", groups = Insert.class)
    private Long subjectId;

    @Schema(description = "商品id")
    private Long productId;
}
