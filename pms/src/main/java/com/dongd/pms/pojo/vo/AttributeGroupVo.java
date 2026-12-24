package com.dongd.pms.pojo.vo;

import com.dongd.pms.pojo.entity.Attribute;
import com.dongd.pms.pojo.entity.AttributeGroup;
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
public class AttributeGroupVo extends AttributeGroup {

    @Schema(description = "属性列表")
    private List<Attribute> attributeList;
}
