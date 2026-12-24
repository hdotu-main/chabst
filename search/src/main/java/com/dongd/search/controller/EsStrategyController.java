package com.dongd.search.controller;

import com.dongd.common.pojo.annotation.PublicAccess;
import com.dongd.common.util.Result;
import com.dongd.search.pojo.entity.EsStrategy;
import com.dongd.search.pojo.qo.EsStrategyQo;
import com.dongd.search.service.EsStrategyService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.NotEmpty;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Validated
@RestController
@RequiredArgsConstructor
@Tag(name = "Elasticsearch策略管理")
@RequestMapping("/es-strategy")
public class EsStrategyController {

    private final EsStrategyService esStrategyService;

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/import")
    @Operation(summary = "导入数据")
    public Result<Void> importAll() {
        return esStrategyService.importAll();
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/create/{id}")
    @Operation(summary = "创建策略")
    public Result<Void> createStrategy(@PathVariable Long id) {
        return esStrategyService.createStrategy(id);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/remove-by-ids")
    @Operation(summary = "根据ids删除策略")
    public Result<Void> removeByIds(@RequestBody @NotEmpty(message = "ids不能为空") List<Long> ids) {
        return esStrategyService.removeByIds(ids);
    }

    @PublicAccess
    @GetMapping("/search")
    @Operation(summary = "搜索策略")
    public Result<List<EsStrategy>> search(@Validated EsStrategyQo esStrategyQo) {
        return esStrategyService.search(esStrategyQo);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/remove-all")
    @Operation(summary = "删除所有策略")
    public Result<Void> removeAll() {
        return esStrategyService.removeAll();
    }
}
