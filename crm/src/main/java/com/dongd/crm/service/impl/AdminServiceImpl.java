package com.dongd.crm.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.digest.DigestUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.dongd.common.constant.RedisConstant;
import com.dongd.common.constant.SystemConstant;
import com.dongd.common.pojo.dto.crm.*;
import com.dongd.common.util.JwtUtil;
import com.dongd.common.util.PageResult;
import com.dongd.common.util.Result;
import com.dongd.common.util.UserHolder;
import com.dongd.crm.mapper.AdminMapper;
import com.dongd.crm.pojo.entity.Admin;
import com.dongd.crm.pojo.vo.CaptchaVo;
import com.dongd.crm.service.IAdminService;
import com.wf.captcha.SpecCaptcha;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * <p>
 * 管理员 服务实现类
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AdminServiceImpl extends ServiceImpl<AdminMapper, Admin> implements IAdminService {

    private final StringRedisTemplate template;
    private final JwtUtil jwtUtil;
    private final HttpServletRequest request;

    @Override
    public Result<CaptchaVo> getCaptcha() {
        SpecCaptcha specCaptcha = new SpecCaptcha(130, 48, 4);
        String secret = UUID.randomUUID().toString();
        String captcha = specCaptcha.text().toLowerCase();

        template.opsForValue().set(
                RedisConstant.CAPTCHA + "admin:" + secret,
                captcha,
                RedisConstant.EXPIRE_CAPTCHA_CODE,
                TimeUnit.MINUTES);

        return Result.success(new CaptchaVo(secret, specCaptcha.toBase64()));
    }

    @Override
    public Result<String> login(AdminLoginDto loginDto) {
        // 验证图形验证码
        String captcha = template.opsForValue().get(RedisConstant.CAPTCHA + "admin:" + loginDto.getSecret());
        if (StrUtil.isEmpty(captcha) || !captcha.equalsIgnoreCase(loginDto.getCaptcha())) {
            return Result.error(SystemConstant.CAPTCHA_WRONG);
        }
        template.delete(RedisConstant.CAPTCHA + "admin:" + loginDto.getSecret());

        // 查找管理员
        Admin admin = lambdaQuery()
                .eq(Admin::getUsername, loginDto.getUsername())
                .eq(Admin::getPassword, DigestUtil.md5Hex(loginDto.getPassword()))
                .one();

        if (admin == null) {
            return Result.error("用户名或密码错误");
        }

        // 检查管理员状态
        if (admin.getStatus() == null || admin.getStatus() == 0) {
            return Result.error("账号已被禁用");
        }

        // 更新最后登录时间
        lambdaUpdate()
                .eq(Admin::getId, admin.getId())
                .set(Admin::getLastLoginTime, LocalDateTime.now())
                .update();

        // 生成 JWT Token
        Map<String, Object> claims = new HashMap<>();
        claims.put("userId", admin.getId());
        claims.put("userType", "admin");
        String token = jwtUtil.generateToken(claims);

        // 单点登录：同一管理员仅保留最新一次登录的会话，旧 Token 自动失效
        template.opsForValue().set(
                RedisConstant.SSO_TOKEN + "admin:" + admin.getId(),
                jwtUtil.getTokenId(token),
                jwtUtil.getExpireMillis(),
                TimeUnit.MILLISECONDS);

        log.info("管理员登录成功: adminId={}, username={}", admin.getId(), admin.getUsername());
        return Result.success(token);
    }

    @Override
    public Result<Void> logout() {
        Long adminId = UserHolder.getUserId();
        String userType = UserHolder.getUserType();
        if (adminId != null && StrUtil.isNotBlank(userType)) {
            template.delete(RedisConstant.SSO_TOKEN + userType + ":" + adminId);
        }
        return Result.success();
    }

    @Override
    public Result<AdminBasicDto> getCurrentAdmin() {
        Long currentAdminId = UserHolder.getUserId();
        if (currentAdminId == null) {
            return Result.error("未获取到管理员信息");
        }

        Admin admin = getById(currentAdminId);
        if (admin == null) {
            return Result.error("管理员不存在");
        }

        return Result.success(BeanUtil.copyProperties(admin, AdminBasicDto.class));
    }

    @Override
    public Result<PageResult<AdminBasicDto>> pageAdmins(Long current, Long size, String keyword, Byte status) {
        long pageNo = current == null || current < 1 ? 1 : current;
        long pageSize = size == null || size < 1 ? 10 : Math.min(size, 100);
        Page<Admin> page = lambdaQuery()
                .eq(status != null, Admin::getStatus, status)
                .and(StrUtil.isNotBlank(keyword), wrapper -> wrapper
                        .like(Admin::getUsername, keyword)
                        .or()
                        .like(Admin::getNickName, keyword))
                .orderByDesc(Admin::getCreateTime)
                .page(new Page<>(pageNo, pageSize));
        List<AdminBasicDto> records = BeanUtil.copyToList(page.getRecords(), AdminBasicDto.class);
        return Result.success(new PageResult<>(page.getTotal(), records));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> addAdmin(AdminAddDto addDto) {
        // 检查用户名是否已存在
        Admin existAdmin = lambdaQuery()
                .eq(Admin::getUsername, addDto.getUsername())
                .one();
        if (existAdmin != null) {
            return Result.error("用户名已存在");
        }

        // 创建新管理员
        Admin admin = new Admin();
        admin.setUsername(addDto.getUsername());
        admin.setPassword(DigestUtil.md5Hex(addDto.getPassword()));
        admin.setNickName(addDto.getNickName());
        admin.setIcon(addDto.getIcon());
        admin.setStatus(addDto.getStatus());
        save(admin);

        log.info("新增管理员: adminId={}, username={}", admin.getId(), admin.getUsername());
        return Result.success();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> updateAdmin(AdminUpdateDto updateDto) {
        Admin admin = getById(updateDto.getId());
        if (admin == null) {
            return Result.error("管理员不存在");
        }

        // 更新信息（不允许更新用户名）
        lambdaUpdate()
                .eq(Admin::getId, updateDto.getId())
                .set(updateDto.getNickName() != null, Admin::getNickName, updateDto.getNickName())
                .set(updateDto.getIcon() != null, Admin::getIcon, updateDto.getIcon())
                .set(updateDto.getStatus() != null, Admin::getStatus, updateDto.getStatus())
                .update();

        log.info("更新管理员信息: adminId={}", updateDto.getId());
        return Result.success();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> deleteAdmin(Long id) {
        Admin admin = getById(id);
        if (admin == null) {
            return Result.error("管理员不存在");
        }

        // 不允许删除当前登录的管理员
        Long currentAdminId = UserHolder.getUserId();
        if (currentAdminId != null && id.equals(currentAdminId)) {
            return Result.error("不能删除当前登录的管理员");
        }

        removeById(id);

        log.info("删除管理员: adminId={}", id);
        return Result.success();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> changePassword(PasswordChangeDto passwordChangeDto) {
        Long currentAdminId = UserHolder.getUserId();
        Long targetAdminId = passwordChangeDto.getAdminId() != null ? passwordChangeDto.getAdminId() : currentAdminId;
        if (currentAdminId == null || !currentAdminId.equals(targetAdminId)) {
            return Result.error("只能修改当前登录管理员的密码");
        }
        Admin admin = getById(targetAdminId);
        if (admin == null) {
            return Result.error("管理员不存在");
        }

        // 验证原密码
        if (!admin.getPassword().equals(DigestUtil.md5Hex(passwordChangeDto.getOldPassword()))) {
            return Result.error("原密码错误");
        }

        // 检查新密码是否与原密码相同
        if (DigestUtil.md5Hex(passwordChangeDto.getNewPassword()).equals(admin.getPassword())) {
            return Result.error("新密码不能与原密码相同");
        }

        // 更新密码
        lambdaUpdate()
                .eq(Admin::getId, targetAdminId)
                .set(Admin::getPassword, DigestUtil.md5Hex(passwordChangeDto.getNewPassword()))
                .update();

        log.info("管理员修改密码: adminId={}", targetAdminId);
        return Result.success();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> resetPassword(Long adminId, String newPassword) {
        Admin admin = getById(adminId);
        if (admin == null) {
            return Result.error("管理员不存在");
        }

        // 重置密码
        lambdaUpdate()
                .eq(Admin::getId, adminId)
                .set(Admin::getPassword, DigestUtil.md5Hex(newPassword))
                .update();

        log.info("管理员重置密码: adminId={}", adminId);
        return Result.success();
    }
}
