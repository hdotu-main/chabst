package com.dongd.sms.controller;


import cn.hutool.core.bean.BeanUtil;
import com.dongd.common.pojo.dto.sms.PointsSettingDto;
import com.dongd.common.util.Result;
import com.dongd.common.valid.Insert;
import com.dongd.common.valid.Update;
import com.dongd.sms.pojo.entity.PointsSetting;
import com.dongd.sms.service.IPointsSettingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * <p>
 *  前端控制器
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
@Tag(name = "积分设置")
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/points-setting")
public class PointsSettingController {

    private final IPointsSettingService pointsSettingService;

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/list")
    @Operation(summary = "查询所有积分设置")
    public Result<List<PointsSetting>> list() {
        return Result.success(pointsSettingService.list());
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/remove-by-id/{id}")
    @Operation(summary = "根据id删除积分设置")
    public Result<Void> removeById(@PathVariable Long id) {
        pointsSettingService.removeById(id);
        return Result.success();
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/save")
    @Operation(summary = "保存积分设置")
    public Result<Void> save(@RequestBody @Validated(Insert.class) PointsSettingDto pointsSettingDto) {
        pointsSettingService.save(BeanUtil.copyProperties(pointsSettingDto, PointsSetting.class));
        return Result.success();
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/update-by-id")
    @Operation(summary = "根据id更新积分设置")
    public Result<Void> updateById(@RequestBody @Validated(Update.class) PointsSettingDto pointsSettingDto) {
        pointsSettingService.updateById(BeanUtil.copyProperties(pointsSettingDto, PointsSetting.class));
        return Result.success();
    }
}
