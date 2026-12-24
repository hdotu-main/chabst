package com.dongd.crm.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.dongd.common.pojo.dto.crm.*;
import com.dongd.common.util.PageResult;
import com.dongd.common.util.Result;
import com.dongd.crm.pojo.entity.Admin;
import com.dongd.crm.pojo.vo.CaptchaVo;

/**
 * <p>
 * 管理员 服务类
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
public interface IAdminService extends IService<Admin> {

    /**
     * 获取验证码
     */
    Result<CaptchaVo> getCaptcha();

    /**
     * 管理员登录
     */
    Result<String> login(AdminLoginDto loginDto);

    /**
     * 管理员退出登录
     */
    Result<Void> logout();

    /**
     * 获取当前登录管理员信息
     */
    Result<AdminBasicDto> getCurrentAdmin();

    /**
     * 分页查询管理员列表（后台管理）
     */
    Result<PageResult<AdminBasicDto>> pageAdmins(Long current, Long size, String keyword, Byte status);

    /**
     * 新增管理员
     */
    Result<Void> addAdmin(AdminAddDto addDto);

    /**
     * 更新管理员信息
     */
    Result<Void> updateAdmin(AdminUpdateDto updateDto);

    /**
     * 删除管理员
     */
    Result<Void> deleteAdmin(Long id);

    /**
     * 修改密码
     */
    Result<Void> changePassword(PasswordChangeDto passwordChangeDto);

    /**
     * 重置密码（管理员操作）
     */
    Result<Void> resetPassword(Long adminId, String newPassword);
}
