package com.dongd.crm.controller;

import com.dongd.common.pojo.annotation.PublicAccess;
import com.dongd.common.pojo.dto.crm.*;
import com.dongd.common.util.PageResult;
import com.dongd.common.util.Result;
import com.dongd.crm.pojo.vo.CaptchaVo;
import com.dongd.crm.service.IAdminService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

/**
 * <p>
 * 管理员 前端控制器
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
@Tag(name = "管理员管理")
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/admin")
public class AdminController {

    private final IAdminService adminService;

    @PublicAccess
    @GetMapping("/captcha")
    @Operation(summary = "获取登录验证码")
    public Result<CaptchaVo> getCaptcha() {
        return adminService.getCaptcha();
    }

    @PublicAccess
    @PostMapping("/login")
    @Operation(summary = "管理员登录")
    public Result<String> login(@RequestBody @Validated AdminLoginDto loginDto) {
        return adminService.login(loginDto);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/logout")
    @Operation(summary = "管理员退出登录")
    public Result<Void> logout() {
        return adminService.logout();
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/current")
    @Operation(summary = "获取当前登录管理员信息")
    public Result<AdminBasicDto> getCurrentAdmin() {
        return adminService.getCurrentAdmin();
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/page")
    @Operation(summary = "分页查询管理员列表")
    public Result<PageResult<AdminBasicDto>> pageAdmins(
            @RequestParam(defaultValue = "1") Long current,
            @RequestParam(defaultValue = "10") Long size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Byte status) {
        return adminService.pageAdmins(current, size, keyword, status);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/add")
    @Operation(summary = "新增管理员")
    public Result<Void> addAdmin(@RequestBody @Validated AdminAddDto addDto) {
        return adminService.addAdmin(addDto);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/update")
    @Operation(summary = "更新管理员信息")
    public Result<Void> updateAdmin(@RequestBody @Validated AdminUpdateDto updateDto) {
        return adminService.updateAdmin(updateDto);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/delete/{id}")
    @Operation(summary = "删除管理员")
    public Result<Void> deleteAdmin(@PathVariable Long id) {
        return adminService.deleteAdmin(id);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/change-password")
    @Operation(summary = "修改密码")
    public Result<Void> changePassword(@RequestBody @Validated PasswordChangeDto passwordChangeDto) {
        return adminService.changePassword(passwordChangeDto);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/reset-password/{adminId}")
    @Operation(summary = "重置管理员密码（管理员操作）")
    public Result<Void> resetPassword(
            @PathVariable Long adminId,
            @RequestParam String newPassword) {
        return adminService.resetPassword(adminId, newPassword);
    }
}
