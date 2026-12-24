package com.dongd.ai.feign;

import com.dongd.common.pojo.dto.pms.ProductDto;
import com.dongd.common.util.Result;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * <p>
 * 商品服务 Feign 客户端(供 AI 客服查询商品)
 * </p>
 *
 * @author Ascence
 */
@FeignClient("pms")
public interface PmsFeignService {

    @GetMapping("/pms/product/get-by-id/{id}")
    @Operation(summary = "通过id查询商品")
    Result<ProductDto> getProductById(@PathVariable Long id);
}
