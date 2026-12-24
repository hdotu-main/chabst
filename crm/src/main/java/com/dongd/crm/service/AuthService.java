package com.dongd.crm.service;

import com.dongd.common.pojo.dto.crm.*;
import com.dongd.common.util.Result;
import com.dongd.crm.pojo.vo.CaptchaVo;

/**
 * <p>
 * 用户表 服务类
 * </p>
 *
 * @author Ascence
 * @since 2026-01-18
 */
public interface AuthService {

    Result<CaptchaVo> getCaptcha();

    Result<Void> getCode(CodeDto codeDto) throws Exception;

    Result<Void> register(RegisterDto registerDto);

    Result<String> login(LoginInfoDto loginInfoDto);

    Result<Void> logout();

    Result<Void> findPassword(FindPwDto findPwDto) throws Exception;

    Result<Void> resetPassword(ResetPwDto resetPwDto);
}
