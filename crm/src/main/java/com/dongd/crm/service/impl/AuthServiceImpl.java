package com.dongd.crm.service.impl;

import cn.hutool.core.util.RandomUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.digest.DigestUtil;
import com.aliyun.dysmsapi20170525.Client;
import com.aliyun.dysmsapi20170525.models.SendSmsRequest;
import com.aliyun.dysmsapi20170525.models.SendSmsResponse;
import com.baomidou.mybatisplus.extension.toolkit.Db;
import com.dongd.common.constant.RedisConstant;
import com.dongd.common.constant.SystemConstant;
import com.dongd.common.pojo.dto.crm.*;
import com.dongd.common.util.JwtUtil;
import com.dongd.common.util.Result;
import com.dongd.common.util.UserHolder;
import com.dongd.crm.pojo.entity.Member;
import com.dongd.crm.pojo.vo.CaptchaVo;
import com.dongd.crm.service.AuthService;
import com.dongd.crm.webSocket.WebSocketServer;
import com.wf.captcha.SpecCaptcha;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * 用户服务实现类
 * <p>
 * 提供用户注册、登录、密码管理、验证码等核心功能
 * </p>
 *
 * @author Ascence
 * @since 2026-01-18
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    /**
     * Redis 字符串模板，用于缓存验证码和分布式锁
     */
    private final StringRedisTemplate template;

    /**
     * 阿里云短信客户端，用于发送短信验证码
     */
    private final Client aliSmsClient;

    /**
     * JWT 工具类，用于生成和解析令牌
     */
    private final JwtUtil jwtUtil;

    /**
     * BCrypt 密码加密器，用于密码的加密和验证
     */
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    /**
     * 获取图形验证码
     * <p>
     * 生成4位随机字符的图形验证码，返回base64编码的图片
     * 验证码存储在Redis中，有效期5分钟
     * </p>
     *
     * @return 包含验证码密钥和base64图片的响应
     */
    @Override
    public Result<CaptchaVo> getCaptcha() {
        // 创建130x48像素的4位验证码
        SpecCaptcha specCaptcha = new SpecCaptcha(130, 48, 4);
        // 生成唯一密钥
        String secret = UUID.randomUUID().toString();
        // 获取验证码文本并转为小写
        String captcha = specCaptcha.text().toLowerCase();

        // 将验证码存入Redis，有效期5分钟
        template.opsForValue().set(
                RedisConstant.CAPTCHA + secret,
                captcha,
                RedisConstant.EXPIRE_CAPTCHA_CODE,
                TimeUnit.MINUTES);

        return Result.success(new CaptchaVo(secret, specCaptcha.toBase64()));
    }

    /**
     * 发送短信验证码（用于注册）
     * <p>
     * 流程：
     * 1. 验证图形验证码
     * 2. 验证手机号格式（11位数字，1开头）
     * 3. 检查手机号是否已注册
     * 4. 检查发送频率限制（1分钟内不能重复发送）
     * 5. 发送短信验证码
     * 6. 将验证码存入Redis，有效期5分钟
     * </p>
     *
     * @param codeDto 包含手机号和图形验证码
     * @return 操作结果
     * @throws Exception 发送短信异常
     */
    @Override
    public Result<Void> getCode(CodeDto codeDto) throws Exception {
        // 验证图形验证码
        String captcha = template.opsForValue().get(RedisConstant.CAPTCHA + codeDto.getSecret());
        if (StrUtil.isEmpty(captcha) || !captcha.equalsIgnoreCase(codeDto.getCaptcha())) {
            return Result.error(SystemConstant.CAPTCHA_WRONG);
        }
        template.delete(RedisConstant.CAPTCHA + codeDto.getSecret());

        String phone = codeDto.getPhone();
        // 验证手机号格式：11位数字，1开头，第二位为3-9
        if (!phone.matches("^1[3-9]\\d{9}$")) {
            return Result.error(SystemConstant.PHONE_WRONG);
        }

        // 检查手机号是否已注册
        Member member = Db.lambdaQuery(Member.class).eq(Member::getPhone, phone).one();
        if (member != null) {
            return Result.error(SystemConstant.PHONE_EXISTS);
        }

        // 检查发送频率限制（防止短信轰炸）
        if (!lock(phone)) {
            return Result.error(SystemConstant.CODE_FREEZING);
        }

        // 生成6位随机数字验证码
        String code = RandomUtil.randomNumbers(6);
        // 构建短信请求
        SendSmsRequest request = new SendSmsRequest()
                .setPhoneNumbers(phone)
                .setSignName("LinkedLight")
                .setTemplateCode("SMS_225460000")
                .setTemplateParam("{\"code\":\"" + code + "\"}");

        // 发送短信
        SendSmsResponse response;
        try {
            response = aliSmsClient.sendSms(request);
        } catch (Exception e) {
            template.delete(RedisConstant.LOCK_CODE + phone);
            log.error("发送短信异常: phone={}", phone, e);
            return Result.error("ChabstMall暂未开通短信服务");
        }
        if (!"OK".equals(response.getBody().getCode())) {
            template.delete(RedisConstant.LOCK_CODE + phone);
            log.error("发送短信失败: phone={}, code={}, response={}", phone, code, response.getBody().getMessage());
            return Result.error("ChabstMall暂未开通短信服务");
        }

        // 将注册验证码存入 Redis，有效期5分钟
        template.opsForValue().set(
                RedisConstant.CODE + "register:" + phone,
                code,
                RedisConstant.EXPIRE_CAPTCHA_CODE,
                TimeUnit.MINUTES
        );

        log.info("发送短信成功: phone={}, code={}", phone, code);
        return Result.success();
    }

    /**
     * 用户注册
     * <p>
     * 流程：
     * 1. 验证短信验证码
     * 2. 检查用户名是否已存在
     * 3. 使用BCrypt加密密码
     * 4. 创建新用户
     * 5. 删除已使用的验证码
     * </p>
     *
     * @param registerDto 注册信息（手机号、用户名、密码、验证码）
     * @return 操作结果
     */
    @Override
    public Result<Void> register(RegisterDto registerDto) {
        String phone = registerDto.getPhone();
        String code = registerDto.getCode();

        if (StrUtil.isBlank(code)) {
            return Result.error(SystemConstant.CODE_WRONG);
        }

        // 验证短信验证码
        String rightCode = template.opsForValue().get(RedisConstant.CODE + "register:" + phone);
        if (StrUtil.isBlank(rightCode) || !code.equals(rightCode)) {
            return Result.error(SystemConstant.CODE_WRONG);
        }

        // 检查手机号是否已存在
        Member phoneMember = Db.lambdaQuery(Member.class).eq(Member::getPhone, phone).one();
        if (phoneMember != null) {
            return Result.error(SystemConstant.PHONE_EXISTS);
        }

        // 检查用户名是否已存在
        Member member = Db.lambdaQuery(Member.class).eq(Member::getUsername, registerDto.getUsername()).one();
        if (member != null) {
            return Result.error(SystemConstant.USERNAME_EXISTS);
        }

        // 检查昵称是否已存在（默认使用用户名作为昵称，昵称在表中唯一）
        Member nicknameMember = Db.lambdaQuery(Member.class).eq(Member::getNickname, registerDto.getUsername()).one();
        if (nicknameMember != null) {
            return Result.error("昵称已被使用");
        }

        // 创建新用户，使用BCrypt加密密码
        Member newUser = new Member();
        newUser.setPhone(phone);
        newUser.setPassword(passwordEncoder.encode(registerDto.getPassword()));
        newUser.setUsername(registerDto.getUsername());
        newUser.setNickname(registerDto.getUsername());
        newUser.setStatus(1);
        Db.save(newUser);

        // 注册成功后删除验证码，防止重复使用
        template.delete(RedisConstant.CODE + "register:" + phone);

        return Result.success();
    }

    /**
     * 用户登录
     * <p>
     * 流程：
     * 1. 验证图形验证码
     * 2. 根据用户名或手机号查找用户
     * 3. 验证密码（支持BCrypt和旧版MD5兼容）
     * 4. 生成JWT Token
     * </p>
     *
     * @param loginInfoDto 登录信息（用户名/手机号、密码、验证码）
     * @return JWT Token
     */
    @Override
    public Result<String> login(LoginInfoDto loginInfoDto) {
        // 验证图形验证码
        String captcha = template.opsForValue().get(RedisConstant.CAPTCHA + loginInfoDto.getSecret());
        if (StrUtil.isEmpty(captcha) || !captcha.equalsIgnoreCase(loginInfoDto.getCaptcha())) {
            return Result.error(SystemConstant.CAPTCHA_WRONG);
        }
        template.delete(RedisConstant.CAPTCHA + loginInfoDto.getSecret());

        // 查找用户（支持用户名或手机号登录）
        Member user = Db.lambdaQuery(Member.class)
                .and(wrapper -> wrapper
                        .eq(Member::getUsername, loginInfoDto.getUsername())
                        .or()
                        .eq(Member::getPhone, loginInfoDto.getUsername())
                )
                .one();

        if (user == null) {
            return Result.error(SystemConstant.VALIDATION_ERROR);
        }

        // 验证密码（支持 BCrypt 和旧版 MD5 兼容）
        boolean passwordValid = false;
        if (StrUtil.isBlank(user.getPassword())) {
            return Result.error(SystemConstant.VALIDATION_ERROR);
        }
        if (passwordEncoder.matches(loginInfoDto.getPassword(), user.getPassword())) {
            // BCrypt 验证
            passwordValid = true;
        } else if (user.getPassword().equals(DigestUtil.md5Hex(loginInfoDto.getPassword()))) {
            // MD5 兼容性验证，验证成功后自动升级为 BCrypt
            passwordValid = true;
            user.setPassword(passwordEncoder.encode(loginInfoDto.getPassword()));
            Db.updateById(user);
            log.info("用户 {} 密码从 MD5 升级为 BCrypt", user.getUsername());
        }

        if (!passwordValid) {
            return Result.error(SystemConstant.VALIDATION_ERROR);
        }

        // 生成 JWT Token，包含用户ID、类型
        Map<String, Object> claims = new HashMap<>();
        claims.put("userId", user.getId());
        claims.put("userType", "user");
        String token = jwtUtil.generateToken(claims);

        // 单点登录：同一账号仅保留最新一次登录的会话，旧 Token 自动失效
        template.opsForValue().set(
                RedisConstant.SSO_TOKEN + "user:" + user.getId(),
                jwtUtil.getTokenId(token),
                jwtUtil.getExpireMillis(),
                TimeUnit.MILLISECONDS);

        // 通知该账号此前在线的终端：已被新登录顶下线
        WebSocketServer.kick(user.getId(), "您的账号已在其他设备登录，当前设备已下线");

        return Result.success(token);
    }

    @Override
    public Result<Void> logout() {
        Long userId = UserHolder.getUserId();
        String userType = UserHolder.getUserType();
        if (userId != null && StrUtil.isNotBlank(userType)) {
            template.delete(RedisConstant.SSO_TOKEN + userType + ":" + userId);
        }
        return Result.success();
    }

    /**
     * 找回密码 - 发送短信验证码
     * <p>
     * 流程：
     * 1. 验证图形验证码
     * 2. 验证手机号格式
     * 3. 检查手机号对应的用户是否存在
     * 4. 检查发送频率限制
     * 5. 发送短信验证码
     * 6. 将验证码存入Redis，有效期5分钟
     * </p>
     *
     * @param findPwDto 包含手机号和图形验证码
     * @return 操作结果
     * @throws Exception 发送短信异常
     */
    @Override
    public Result<Void> findPassword(FindPwDto findPwDto) throws Exception {
        // 验证图形验证码
        String captcha = template.opsForValue().get(RedisConstant.CAPTCHA + findPwDto.getSecret());
        if (StrUtil.isEmpty(captcha) || !captcha.equalsIgnoreCase(findPwDto.getCaptcha())) {
            return Result.error(SystemConstant.CAPTCHA_WRONG);
        }
        template.delete(RedisConstant.CAPTCHA + findPwDto.getSecret());

        String phone = findPwDto.getPhone();

        // 验证手机号格式：11位数字，1开头，第二位为3-9
        if (!phone.matches("^1[3-9]\\d{9}$")) {
            return Result.error(SystemConstant.PHONE_WRONG);
        }

        // 查找用户
        Member user = Db.lambdaQuery(Member.class).eq(Member::getPhone, phone).one();
        if (user == null) {
            return Result.error(SystemConstant.USER_NOT_EXISTS);
        }

        // 检查发送频率限制（防止短信轰炸）
        if (!lock(phone)) {
            return Result.error(SystemConstant.CODE_FREEZING);
        }

        // 生成6位随机数字验证码
        String code = RandomUtil.randomNumbers(6);
        // 构建短信请求
        SendSmsRequest request = new SendSmsRequest()
                .setPhoneNumbers(phone)
                .setSignName("LinkedLight")
                .setTemplateCode("SMS_225460000")
                .setTemplateParam("{\"code\":\"" + code + "\"}");

        // 发送短信
        SendSmsResponse response;
        try {
            response = aliSmsClient.sendSms(request);
        } catch (Exception e) {
            template.delete(RedisConstant.LOCK_CODE + phone);
            log.error("发送短信异常: phone={}", phone, e);
            return Result.error("ChabstMall暂未开通短信服务");
        }
        if (!"OK".equals(response.getBody().getCode())) {
            template.delete(RedisConstant.LOCK_CODE + phone);
            log.error("发送短信失败: phone={}, code={}, response={}", phone, code, response.getBody().getMessage());
            return Result.error("ChabstMall暂未开通短信服务");
        }

        // 将重置密码验证码存入 Redis，有效期5分钟
        template.opsForValue().set(
                RedisConstant.CODE + "reset:" + phone,
                code,
                RedisConstant.EXPIRE_CAPTCHA_CODE,
                TimeUnit.MINUTES
        );

        log.info("发送短信成功: phone={}, code={}", phone, code);
        return Result.success();
    }

    /**
     * 重置密码
     * <p>
     * 流程：
     * 1. 验证短信验证码
     * 2. 使用BCrypt加密新密码
     * 3. 更新用户密码
     * 4. 删除已使用的验证码
     * </p>
     *
     * @param resetPwDto 包含手机号、新密码和验证码
     * @return 操作结果
     */
    @Override
    public Result<Void> resetPassword(ResetPwDto resetPwDto) {
        String phone = resetPwDto.getPhone();
        String code = resetPwDto.getCode();

        if (StrUtil.isBlank(code)) {
            return Result.error(SystemConstant.CODE_WRONG);
        }

        // 验证短信验证码
        String rightCode = template.opsForValue().get(RedisConstant.CODE + "reset:" + phone);
        if (StrUtil.isBlank(rightCode) || !code.equals(rightCode)) {
            return Result.error(SystemConstant.CODE_WRONG);
        }

        // 更新密码，使用BCrypt加密
        boolean updated = Db.lambdaUpdate(Member.class)
                .eq(Member::getPhone, phone)
                .set(Member::getPassword, passwordEncoder.encode(resetPwDto.getPassword()))
                .update();

        if (!updated) {
            return Result.error(SystemConstant.USER_NOT_EXISTS);
        }

        // 密码重置成功后删除验证码，防止重复使用
        template.delete(RedisConstant.CODE + "reset:" + phone);

        return Result.success();
    }

    /**
     * 获取发送验证码的分布式锁
     * <p>
     * 使用Redis的setIfAbsent实现简单的分布式锁，防止用户频繁发送短信验证码
     * 锁定时间为1分钟
     * </p>
     *
     * @param phone 手机号
     * @return 是否获取锁成功
     */
    private boolean lock(String phone) {
        return Boolean.TRUE.equals(template.opsForValue().setIfAbsent(
                RedisConstant.LOCK_CODE + phone,
                "",
                1,
                TimeUnit.MINUTES));
    }
}
