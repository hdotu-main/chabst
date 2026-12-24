package com.dongd.sms.feign;

import com.dongd.common.pojo.dto.pms.CategoryBasicDto;
import com.dongd.common.pojo.dto.pms.ProductBasicDto;
import com.dongd.common.pojo.dto.pms.ProductSmsDto;
import com.dongd.common.util.Result;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.constraints.NotEmpty;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@FeignClient("pms")
public interface PmsFeignService {

    @GetMapping("/pms/category/list-basic-by-ids")
    @Operation(summary = "根据ids获取分类基础信息")
    Result<List<CategoryBasicDto>> listBasicCategoryByIds(@RequestParam @NotEmpty(message = "ids不能为空") List<Long> ids);

    @GetMapping("/pms/product/list-basic-by-ids")
    @Operation(summary = "通过ids查询商品基础信息")
    Result<List<ProductBasicDto>> listBasicProductByIds(@RequestParam @NotEmpty(message = "ids不能为空") List<Long> ids);

    @PutMapping("/pms/product/update-batch-sms")
    @Operation(summary = "批量更新商品")
    Result<Void> updateBatch(@RequestBody List<ProductSmsDto> products);
}
