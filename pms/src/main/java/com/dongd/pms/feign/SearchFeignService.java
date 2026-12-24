package com.dongd.pms.feign;

import com.dongd.common.util.Result;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.constraints.NotEmpty;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.List;

@FeignClient("search")
public interface SearchFeignService {

    @PostMapping("/search/es-product/create/{id}")
    @Operation(summary = "根据id创建商品")
    Result<Void> create(@PathVariable Long id);

    @DeleteMapping("/search/es-product/remove-batch")
    @Operation(summary = "根据ids批量删除商品")
    Result<Void> removeBatchByIds(@RequestBody @NotEmpty(message = "ids不能为空") List<Long> ids);
}
