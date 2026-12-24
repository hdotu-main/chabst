package com.dongd.search.controller;

import com.dongd.common.pojo.annotation.PublicAccess;
import com.dongd.common.util.PageResult;
import com.dongd.common.util.Result;
import com.dongd.search.pojo.entity.EsProduct;
import com.dongd.search.pojo.qo.EsProductEasyQo;
import com.dongd.search.pojo.qo.EsProductIntegrativeQo;
import com.dongd.search.pojo.qo.EsProductRecommendQo;
import com.dongd.search.service.EsProductService;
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
@Tag(name = "Elasticsearch商品管理")
@RequestMapping("/es-product")
public class EsProductController {

    private final EsProductService esProductService;

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/import")
    @Operation(summary = "导入所有商品数据到Elasticsearch")
    public Result<Integer> importAll() {
        return esProductService.importAll();
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/create/{id}")
    @Operation(summary = "根据id创建商品")
    public Result<Void> create(@PathVariable Long id) {
        return esProductService.create(id);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/remove-batch")
    @Operation(summary = "根据ids批量删除商品")
    public Result<Void> removeBatchByIds(@RequestBody @NotEmpty(message = "ids不能为空") List<Long> ids) {
        return esProductService.removeBatchByIds(ids);
    }

    @PublicAccess
    @GetMapping("/easy-search")
    @Operation(summary = "根据名称、副标题、品牌名、类别名进行简单模糊滚动查询")
    public Result<PageResult<EsProduct>> easySearch(@Validated EsProductEasyQo esProductEasyQo) {
        return Result.success(esProductService.easySearch(esProductEasyQo));
    }

    @PublicAccess
    @GetMapping("/integrative-search")
    @Operation(summary = "根据名称、副标题、品牌名、类别名、品牌id、类别id进行复杂模糊查询")
    public Result<PageResult<EsProduct>> integrativeSearch(@Validated EsProductIntegrativeQo esProductIntegrativeQo) {
        return Result.success(esProductService.integrativeSearch(esProductIntegrativeQo));
    }

    @PublicAccess
    @GetMapping("/recommend-search")
    @Operation(summary = "根据商品id进行推荐查询")
    public Result<PageResult<EsProduct>> recommendSearch(@Validated EsProductRecommendQo esProductRecommendQo) {
        return Result.success(esProductService.recommendSearch(esProductRecommendQo));
    }

    @PublicAccess
    @GetMapping("/list-association")
    @Operation(summary = "根据关键字获取联想词列表")
    public Result<List<String>> listAssociation(@NotEmpty(message = "关键字不能为空") String keyword) {
        return Result.success(esProductService.listAssociation(keyword));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/remove-all")
    @Operation(summary = "删除所有商品数据")
    public Result<Void> removeAll() {
        return esProductService.removeAll();
    }
}
