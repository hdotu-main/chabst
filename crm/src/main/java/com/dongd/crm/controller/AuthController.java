package com.dongd.crm.controller;


import cn.hutool.core.bean.BeanUtil;
import com.dongd.common.pojo.annotation.PublicAccess;
import com.dongd.common.pojo.dto.crm.*;
import com.dongd.common.util.Result;
import com.dongd.crm.pojo.vo.CaptchaVo;
import com.dongd.crm.pojo.vo.MemberBasicVo;
import com.dongd.crm.service.AuthService;
import com.dongd.crm.service.IMemberService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

/**
 * 会员登录制器
 * <p>
 * 提供会员注册、登录、密码找回、验证码获取等功能
 * </p>
 *
 * @author Ascence
 * @since 2026-01-18
 */
@Validated
@RestController
@Tag(name = "会员登录")
@RequiredArgsConstructor
@RequestMapping("/auth")
public class AuthController {

    /**
     * 用户服务接口
     */
    private final AuthService userService;
    private final IMemberService memberService;

    /**
     * 根据用户ID获取用户基本信息
     * <p>
     * 需要用户角色权限
     * </p>
     *
     * @param id 用户ID
     * @return 用户基本信息
     */
    @PreAuthorize("hasRole('USER')")
    @GetMapping("/get-by-id/{id}")
    @Operation(summary = "根据ID获取用户信息")
    public Result<MemberBasicVo> getById(@PathVariable Long id) {
        return Result.success(BeanUtil.copyProperties(memberService.getById(id), MemberBasicVo.class));
    }

    /**
     * 获取图形验证码
     * <p>
     * 生成图形验证码并返回base64编码的图片和验证码密钥
     * </p>
     *
     * @return 验证码信息（包含密钥和base64图片）
     */
    @PublicAccess
    @GetMapping("/captcha")
    @Operation(summary = "获取图形验证码")
    public Result<CaptchaVo> getCaptcha() {
        return userService.getCaptcha();
    }

    /**
     * 发送短信验证码
     * <p>
     * 用于用户注册，验证手机号并发送6位数字验证码
     * </p>
     *
     * @param codeDto 包含手机号和图形验证码
     * @return 操作结果
     */
    @PublicAccess
    @PostMapping("/code")
    @Operation(summary = "发送短信验证码")
    public Result<Void> getCode(@RequestBody @Validated CodeDto codeDto) throws Exception {
        return userService.getCode(codeDto);
    }

    /**
     * 用户注册
     * <p>
     * 通过手机号、用户名和密码创建新用户账号
     * </p>
     *
     * @param registerDto 注册信息（手机号、用户名、密码、验证码）
     * @return 操作结果
     */
    @PublicAccess
    @PostMapping("/register")
    @Operation(summary = "用户注册")
    public Result<Void> register(@RequestBody @Validated RegisterDto registerDto) {
        return userService.register(registerDto);
    }

    /**
     * 用户登录
     * <p>
     * 支持用户名或手机号登录，成功后返回JWT Token
     * </p>
     *
     * @param loginInfoDto 登录信息（用户名/手机号、密码、验证码）
     * @return JWT Token
     */
    @PublicAccess
    @PostMapping("/login")
    @Operation(summary = "用户登录")
    public Result<String> login(@RequestBody @Validated LoginInfoDto loginInfoDto) {
        return userService.login(loginInfoDto);
    }

    /**
     * 退出登录（单点登录/注销当前终端会话）
     */
    @PreAuthorize("hasRole('USER')")
    @PostMapping("/logout")
    @Operation(summary = "退出登录")
    public Result<Void> logout() {
        return userService.logout();
    }

    /**
     * 找回密码
     * <p>
     * 通过手机号找回密码，发送短信验证码用于后续重置密码
     * </p>
     *
     * @param findPwDto 包含手机号和图形验证码
     * @return 操作结果
     */
    @PublicAccess
    @PostMapping("/findPassword")
    @Operation(summary = "找回密码", description = "通过手机号找回密码，发送短信验证码")
    public Result<Void> findPassword(@RequestBody @Validated FindPwDto findPwDto) throws Exception {
        return userService.findPassword(findPwDto);
    }

    /**
     * 重置密码
     * <p>
     * 通过短信验证码验证后重置用户密码
     * </p>
     *
     * @param resetPwDto 包含手机号、新密码和验证码
     * @return 操作结果
     */
    @PublicAccess
    @PutMapping("/resetPassword")
    @Operation(summary = "重置密码")
    public Result<Void> resetPassword(@RequestBody @Validated ResetPwDto resetPwDto) {
        return userService.resetPassword(resetPwDto);
    }
}
