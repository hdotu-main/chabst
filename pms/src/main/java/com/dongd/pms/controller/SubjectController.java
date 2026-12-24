package com.dongd.pms.controller;


import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.dongd.pms.pojo.entity.Subject;
import com.dongd.pms.pojo.qo.SubjectQo;
import com.dongd.pms.service.ISubjectService;
import com.dongd.common.pojo.annotation.PublicAccess;
import com.dongd.common.pojo.dto.pms.SubjectDto;
import com.dongd.common.util.PageResult;
import com.dongd.common.util.Result;
import com.dongd.common.valid.Insert;
import com.dongd.common.valid.Update;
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
 * 专题 前端控制器
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
@Tag(name = "专题")
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/subject")
public class SubjectController {

    private final ISubjectService subjectService;

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/list")
    @Operation(summary = "获取全部专题")
    public Result<List<Subject>> list(@RequestParam(defaultValue = "1") Long current,
                                      @RequestParam(defaultValue = "100") Long size) {
        // 添加分页参数限制，防止返回过多数据
        size = Math.min(size, 100L);
        Page<Subject> page = subjectService.lambdaQuery()
                .page(new Page<>(current, size));
        return Result.success(page.getRecords());
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/page")
    @Operation(summary = "分页获取专题")
    public Result<PageResult<Subject>> page(@Validated SubjectQo subjectQo) {
        return Result.success(subjectService.pageItem(subjectQo));
    }

    @PublicAccess
    @GetMapping("/get-by-id/{id}")
    @Operation(summary = "根据id获取专题")
    public Result<Subject> getById(@PathVariable Long id) {
        return Result.success(subjectService.getById(id));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("remove-batch-by-ids")
    @Operation(summary = "批量删除专题")
    public Result<Void> removeBatchByIds(@RequestBody @NotEmpty(message = "ids不能为空") List<Long> ids) {
        return subjectService.deleteBatchByIds(ids);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/load-or-unload/{id}")
    @Operation(summary = "上架专题或下架专题")
    public Result<Void> load(@PathVariable Long id) {
        return subjectService.load(id);
    }

    @PublicAccess
    @GetMapping("/get-current-subject")
    @Operation(summary = "获取当前专题")
    public Result<Subject> getCurrentSubject() {
        return Result.success(subjectService.getCurrentSubject());
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/save")
    @Operation(summary = "保存专题")
    public Result<Void> save(@RequestBody @Validated(Insert.class) SubjectDto subjectDto) {
        return subjectService.add(subjectDto);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/update-by-id")
    @Operation(summary = "根据id更新专题")
    public Result<Void> updateById(@RequestBody @Validated(Update.class) SubjectDto subjectDto) {
        return subjectService.modifyById(subjectDto);
    }
}
