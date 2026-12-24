package com.dongd.crm.feign;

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

    @PostMapping("/search/es-strategy/create/{id}")
    @Operation(summary = "创建策略")
    Result<Void> createStrategy(@PathVariable Long id);

    @DeleteMapping("/search/es-strategy/remove-by-ids")
    @Operation(summary = "根据ids删除策略")
    Result<Void> removeByIds(@RequestBody @NotEmpty(message = "ids不能为空") List<Long> ids);
}
