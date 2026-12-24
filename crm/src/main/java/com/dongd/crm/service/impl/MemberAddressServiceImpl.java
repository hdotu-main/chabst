package com.dongd.crm.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.dongd.common.pojo.dto.crm.MemberAddressDto;
import com.dongd.common.util.Result;
import com.dongd.common.util.UserHolder;
import com.dongd.crm.mapper.MemberAddressMapper;
import com.dongd.crm.pojo.entity.Member;
import com.dongd.crm.pojo.entity.MemberAddress;
import com.dongd.crm.service.IMemberAddressService;
import com.dongd.crm.service.IMemberService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * <p>
 * 会员地址表 服务实现类
 * </p>
 *
 * @author Ascence
 * @since 2026-01-18
 */
@Service
@RequiredArgsConstructor
public class MemberAddressServiceImpl extends ServiceImpl<MemberAddressMapper, MemberAddress> implements IMemberAddressService {

    private final IMemberService memberService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> add(MemberAddressDto memberAddressDto) {
        Long memberId = UserHolder.getUserId();
        if (memberId == null) {
            return Result.error("请先登录");
        }
        Member member = memberService.getById(memberId);
        if (member == null) {
            return Result.error("用户不存在");
        }
        MemberAddress memberAddress = BeanUtil.copyProperties(memberAddressDto, MemberAddress.class);
        memberAddress.setId(null);
        memberAddress.setMemberId(memberId);
        // DTO 使用 userName，实体字段为 memberName
        String memberName = StrUtil.isNotBlank(memberAddressDto.getUserName())
                ? memberAddressDto.getUserName()
                : member.getNickname();
        memberAddress.setMemberName(memberName);

        boolean hasAddress = lambdaQuery().eq(MemberAddress::getMemberId, memberId).exists();
        boolean setDefault = Integer.valueOf(1).equals(memberAddressDto.getDefaultStatus()) || !hasAddress;
        if (setDefault) {
            lambdaUpdate()
                    .eq(MemberAddress::getMemberId, memberId)
                    .set(MemberAddress::getDefaultStatus, 0)
                    .update();
        }
        memberAddress.setDefaultStatus(setDefault ? 1 : 0);
        save(memberAddress);
        return Result.success();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> modify(MemberAddressDto memberAddressDto) {
        Long memberId = UserHolder.getUserId();
        if (memberId == null) {
            return Result.error("请先登录");
        }
        if (memberAddressDto.getId() == null) {
            return Result.error("地址id不能为空");
        }
        MemberAddress existing = lambdaQuery()
                .eq(MemberAddress::getId, memberAddressDto.getId())
                .eq(MemberAddress::getMemberId, memberId)
                .one();
        if (existing == null) {
            return Result.error("地址不存在或无权操作");
        }

        MemberAddress memberAddress = BeanUtil.copyProperties(memberAddressDto, MemberAddress.class);
        memberAddress.setMemberId(memberId);
        if (StrUtil.isNotBlank(memberAddressDto.getUserName())) {
            memberAddress.setMemberName(memberAddressDto.getUserName());
        }
        if (memberAddressDto.getDefaultStatus() == null) {
            memberAddress.setDefaultStatus(existing.getDefaultStatus());
        }
        if (Integer.valueOf(1).equals(memberAddressDto.getDefaultStatus())) {
            lambdaUpdate()
                    .eq(MemberAddress::getMemberId, memberId)
                    .set(MemberAddress::getDefaultStatus, 0)
                    .update();
        }
        updateById(memberAddress);
        return Result.success();
    }

    @Override
    public List<MemberAddress> listByUserId(Long userId) {
        Long currentUserId = UserHolder.getUserId();
        // 普通请求只能查询当前登录用户的地址，内部调用未携带用户上下文时才使用传入的 userId
        Long queryUserId = currentUserId != null ? currentUserId : userId;
        if (queryUserId == null) {
            return List.of();
        }
        return lambdaQuery()
                .eq(MemberAddress::getMemberId, queryUserId)
                .orderByDesc(MemberAddress::getDefaultStatus)
                .list();
    }
}
