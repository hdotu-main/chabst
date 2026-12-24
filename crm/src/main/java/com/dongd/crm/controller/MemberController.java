package com.dongd.crm.controller;


import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.extension.toolkit.Db;
import com.dongd.common.pojo.annotation.PublicAccess;
import com.dongd.common.pojo.dto.crm.MemberBasicDto;
import com.dongd.common.pojo.dto.crm.MemberDetailDto;
import com.dongd.common.constant.RedisConstant;
import com.dongd.common.util.CacheVersionUtil;
import com.dongd.common.util.Result;
import com.dongd.common.util.UserHolder;
import com.dongd.crm.pojo.entity.Follow;
import com.dongd.crm.pojo.entity.Member;
import com.dongd.crm.pojo.vo.MemberBasicVo;
import com.dongd.crm.pojo.vo.MemberDetailVo;
import com.dongd.crm.pojo.vo.MemberUnreadVo;
import com.dongd.crm.pojo.vo.MemberVo;
import com.dongd.crm.service.IMemberService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.List;

/**
 * <p>
 * 会员表 前端控制器
 * </p>
 *
 * @author Ascence
 * @since 2026-01-18
 */
@Validated
@RestController
@Tag(name = "会员管理")
@RequiredArgsConstructor
@RequestMapping("/member")
public class MemberController {

    private final IMemberService memberService;
    private final CacheVersionUtil cacheVersionUtil;

    @PublicAccess
    @GetMapping("/get-by-id/{id}")
    @Operation(summary = "根据id获取会员")
    public Result<MemberVo> getById(@PathVariable Long id) {
        Member member = memberService.getById(id);
        if (member == null) {
            return Result.error("用户不存在");
        }
        MemberVo memberVo = BeanUtil.copyProperties(member, MemberVo.class);

        // 检查当前登录用户是否关注了该用户
        Long currentUserId = UserHolder.getUserId();
        if (currentUserId != null) {
            boolean isFollowing = Db.lambdaQuery(Follow.class)
                    .eq(Follow::getMemberId, currentUserId)
                    .eq(Follow::getFollowId, id)
                    .exists();
            boolean isFan = Db.lambdaQuery(Follow.class)
                    .eq(Follow::getMemberId, id)
                    .eq(Follow::getFollowId, currentUserId)
                    .exists();
            memberVo.setFollowStatus(isFollowing);
            memberVo.setFanStatus(isFan);
        }

        return Result.success(memberVo);
    }

    @PreAuthorize("hasRole('USER')")
    @GetMapping("/basic")
    @Operation(summary = "获取当前用户基本信息")
    public Result<MemberBasicVo> basic() {
        return Result.success(memberService.getBasic());
    }

    @PreAuthorize("hasRole('USER')")
    @GetMapping("/unread")
    @Operation(summary = "获取当前用户未读消息数")
    public Result<MemberUnreadVo> unread() {
        return Result.success(memberService.getUnread());
    }

    @PreAuthorize("hasRole('USER')")
    @GetMapping("/detail")
    @Operation(summary = "获取当前用户详细信息")
    public Result<MemberDetailVo> detail() {
        return Result.success(memberService.getDetail());
    }

    @PreAuthorize("hasRole('USER')")
    @PostMapping("/uploadAvatar")
    @Operation(summary = "上传头像")
    public Result<String> uploadAvatar(@RequestParam(required = false) MultipartFile file) throws Exception {
        return memberService.uploadAvatar(file);
    }

    @PreAuthorize("hasRole('USER')")
    @PutMapping("/update")
    @Operation(summary = "更新用户详情")
    public Result<Void> updateDetail(@Validated @RequestBody @NotNull(message = "会员详情不能为空") MemberDetailDto memberDetailDto) {
        return memberService.updateDetail(memberDetailDto);
    }

    @PublicAccess
    @GetMapping("/getFollow")
    @Operation(summary = "根据id获取用户关注列表")
    public Result<List<MemberVo>> pageFollow(
            @Parameter(description = "页码") @RequestParam(defaultValue = "1") Long current, Long targetId) {
        return Result.success(memberService.pageFollow(current, targetId));
    }

    @PublicAccess
    @GetMapping("/getFans")
    @Operation(summary = "根据id获取用户粉丝列表")
    public Result<List<MemberVo>> pageFans(
            @Parameter(description = "页码") @RequestParam(defaultValue = "1") Long current, Long targetId) {
        return Result.success(memberService.pageFans(current, targetId));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/list-all")
    @Operation(summary = "获取所有会员列表")
    public Result<List<MemberBasicDto>> listAll() {
        return Result.success(BeanUtil.copyToList(memberService.list(), MemberBasicDto.class));
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'USER')")
    @GetMapping("/get-one-by-id/{id}")
    @Operation(summary = "根据id获取会员")
    public Result<MemberBasicDto> getOneById(@PathVariable Long id) {
        return Result.success(BeanUtil.copyProperties(memberService.getById(id), MemberBasicDto.class));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/update-points")
    @Operation(summary = "更新会员积分")
    public Result<Void> updatePoints(Long id, BigDecimal points) {
        if (id == null || points == null) {
            return Result.error("参数不能为空");
        }
        if (points.compareTo(BigDecimal.ZERO) < 0) {
            return Result.error("积分不能为负数");
        }
        boolean updated = memberService.lambdaUpdate()
                .eq(Member::getId, id)
                .set(Member::getPoints, points.intValue())
                .update();
        if (updated) {
            cacheVersionUtil.bumpAfterCommit(RedisConstant.MEMBER_BASIC_VERSION + id);
        }
        return updated ? Result.success() : Result.error("会员不存在");
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/add-points")
    @Operation(summary = "增加会员积分")
    public Result<Void> addPoints(Long id, BigDecimal points) {
        if (id == null || points == null) {
            return Result.error("参数不能为空");
        }
        int delta = points.intValue();
        if (delta == 0) {
            return Result.success();
        }
        boolean updated = memberService.lambdaUpdate()
                .eq(Member::getId, id)
                .setIncrBy(Member::getPoints, delta)
                .update();
        if (updated) {
            cacheVersionUtil.bumpAfterCommit(RedisConstant.MEMBER_BASIC_VERSION + id);
        }
        return updated ? Result.success() : Result.error("会员不存在");
    }
}
