package com.dongd.search.controller;

import com.dongd.common.pojo.annotation.PublicAccess;
import com.dongd.common.util.Result;
import com.dongd.search.pojo.entity.EsMember;
import com.dongd.search.pojo.qo.EsMemberQo;
import com.dongd.search.service.EsMemberService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.parameters.RequestBody;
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
@Tag(name = "Elasticsearch会员管理")
@RequestMapping("/es-member")
public class EsMemberController {

    private final EsMemberService esMemberService;

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/import")
    @Operation(summary = "导入会员数据到Elasticsearch")
    public Result<Void> importAll() {
        return esMemberService.importAll();
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/create/{id}")
    @Operation(summary = "创建会员")
    public Result<Void> create(@PathVariable Long id) {
        return esMemberService.create(id);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/remove-by-ids")
    @Operation(summary = "根据ids删除")
    public Result<Void> removeByIds(@RequestBody @NotEmpty(message = "ids不能为空") List<Long> ids) {
        return esMemberService.removeByIds(ids);
    }

    @PublicAccess
    @GetMapping("/search")
    @Operation(summary = "搜索")
    public Result<List<EsMember>> search(@Validated EsMemberQo esMemberQo) {
        return Result.success(esMemberService.search(esMemberQo));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/remove-all")
    @Operation(summary = "删除所有")
    public Result<Void> removeAll() {
        return esMemberService.removeAll();
    }
}
