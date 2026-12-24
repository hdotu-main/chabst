package com.dongd.pms.controller;


import cn.hutool.core.bean.BeanUtil;
import com.dongd.common.pojo.annotation.PublicAccess;
import com.dongd.pms.pojo.entity.SubjectProductRelation;
import com.dongd.pms.service.ISubjectProductRelationService;
import com.dongd.common.pojo.dto.pms.SubjectProductRelationDto;
import com.dongd.common.util.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.NotEmpty;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * <p>
 * 专题商品关系 前端控制器
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
@Tag(name = "专题商品关系")
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/subject-product-relation")
public class SubjectProductRelationController {

    private final ISubjectProductRelationService subjectProductRelationService;

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/save-batch")
    @Operation(summary = "批量保存专题商品关系")
    public Result<Void> saveBatch(@RequestBody @Validated @NotEmpty(message = "专题商品关系不能为空") List<SubjectProductRelationDto> subjectProductRelationDTOList) {
        return subjectProductRelationService.addBatch(subjectProductRelationDTOList);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/remove-batch-by-product-ids")
    @Operation(summary = "根据商品ids批量删除专题商品关系")
    public Result<Void> removeBatchByProductIds(@RequestBody @NotEmpty(message = "商品id不能为空") List<Long> productIds) {
        return subjectProductRelationService.removeBatchByProductIds(productIds);
    }

    @PublicAccess
    @GetMapping("/list-by-product-id")
    @Operation(summary = "根据商品id查询专题商品关系")
    public Result<List<SubjectProductRelationDto>> listByProductId(Long productId) {
        return Result.success(
                BeanUtil.copyToList(subjectProductRelationService.lambdaQuery()
                        .eq(SubjectProductRelation::getProductId, productId)
                        .list(), SubjectProductRelationDto.class)
        );
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/list-product-ids-by-subject-id/{id}")
    @Operation(summary = "根据专题id查询商品ids")
    public Result<List<Long>> listProductIdsBySubjectId(@PathVariable Long id) {
        return Result.success(subjectProductRelationService.listProductIdsBySubjectId(id));
    }
}
