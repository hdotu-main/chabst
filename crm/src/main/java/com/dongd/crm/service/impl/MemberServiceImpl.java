package com.dongd.crm.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.baomidou.mybatisplus.extension.toolkit.Db;
import com.dongd.common.constant.RedisConstant;
import com.dongd.common.constant.SystemConstant;
import com.dongd.common.pojo.dto.crm.MemberDetailDto;
import com.dongd.common.util.CacheVersionUtil;
import com.dongd.common.util.MinioUtil;
import com.dongd.common.util.Result;
import com.dongd.common.util.UserHolder;
import com.dongd.crm.mapper.MemberMapper;
import com.dongd.crm.pojo.entity.Follow;
import com.dongd.crm.pojo.entity.Member;
import com.dongd.crm.pojo.entity.Strategy;
import com.dongd.crm.pojo.vo.MemberBasicVo;
import com.dongd.crm.pojo.vo.MemberDetailVo;
import com.dongd.crm.pojo.vo.MemberUnreadVo;
import com.dongd.crm.pojo.vo.MemberVo;
import com.dongd.crm.service.IFollowService;
import com.dongd.crm.service.IMemberService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * <p>
 * 会员表 服务实现类
 * </p>
 *
 * @author Ascence
 * @since 2026-01-18
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MemberServiceImpl extends ServiceImpl<MemberMapper, Member> implements IMemberService {

    private final StringRedisTemplate template;
    private final MinioUtil minioUtil;
    private final IFollowService followService;
    private final CacheVersionUtil cacheVersionUtil;

    @Override
    public MemberBasicVo getBasic() {
        Long memberId = UserHolder.getUserId();
        String dataKey = buildBasicDataKey(memberId);
        try {
            String cached = template.opsForValue().get(dataKey);
            if (cached != null) {
                return JSONUtil.toBean(cached, MemberBasicVo.class);
            }
        } catch (Exception e) {
            log.warn("读取会员基本信息缓存失败, memberId={}: {}", memberId, e.getMessage());
            return loadBasic(memberId);
        }
        MemberBasicVo memberBasicVo = loadBasic(memberId);
        if (memberBasicVo != null) {
            try {
                template.opsForValue().set(dataKey, JSONUtil.toJsonStr(memberBasicVo),
                        RedisConstant.MEMBER_BASIC_TTL, TimeUnit.MINUTES);
            } catch (Exception e) {
                log.warn("写入会员基本信息缓存失败, memberId={}: {}", memberId, e.getMessage());
            }
        }
        return memberBasicVo;
    }

    private String buildBasicDataKey(Long memberId) {
        String versionKey = RedisConstant.MEMBER_BASIC_VERSION + memberId;
        String version = null;
        try {
            version = template.opsForValue().get(versionKey);
            if (StrUtil.isBlank(version)) {
                template.opsForValue().setIfAbsent(versionKey, "0");
                version = template.opsForValue().get(versionKey);
            }
        } catch (Exception e) {
            log.warn("获取会员基本信息缓存版本失败, memberId={}: {}", memberId, e.getMessage());
        }
        if (StrUtil.isBlank(version)) {
            version = "0";
        }
        return RedisConstant.MEMBER_BASIC_DATA + memberId + ":" + version;
    }

    private MemberBasicVo loadBasic(Long memberId) {
        Member member = getById(memberId);
        if (member == null) {
            return null;
        }
        return BeanUtil.copyProperties(member, MemberBasicVo.class);
    }

    @Override
    public MemberUnreadVo getUnread() {
        Long memberId = UserHolder.getUserId();
        String dataKey = buildUnreadDataKey(memberId);
        try {
            String cached = template.opsForValue().get(dataKey);
            if (cached != null) {
                return JSONUtil.toBean(cached, MemberUnreadVo.class);
            }
        } catch (Exception e) {
            log.warn("读取未读数缓存失败, memberId={}: {}", memberId, e.getMessage());
            return loadUnread(memberId);
        }
        MemberUnreadVo unreadVo = loadUnread(memberId);
        try {
            template.opsForValue().set(dataKey, JSONUtil.toJsonStr(unreadVo),
                    RedisConstant.MEMBER_UNREAD_TTL, TimeUnit.MINUTES);
        } catch (Exception e) {
            log.warn("写入未读数缓存失败, memberId={}: {}", memberId, e.getMessage());
        }
        return unreadVo;
    }

    private String buildUnreadDataKey(Long memberId) {
        String versionKey = RedisConstant.MEMBER_UNREAD_VERSION + memberId;
        String version = null;
        try {
            version = template.opsForValue().get(versionKey);
        } catch (Exception e) {
            log.warn("获取未读数缓存版本失败, memberId={}: {}", memberId, e.getMessage());
        }
        if (StrUtil.isBlank(version)) {
            version = "0";
        }
        return RedisConstant.MEMBER_UNREAD_DATA + memberId + ":" + version;
    }

    private MemberUnreadVo loadUnread(Long memberId) {
        String notice = template.opsForValue().get(RedisConstant.UNREAD_NOTICE + memberId);
        String commentReply = template.opsForValue().get(RedisConstant.UNREAD_COMMENT_REPLY + memberId);
        String discussion = template.opsForValue().get(RedisConstant.UNREAD_DISCUSSION + memberId);
        Map<Object, Object> map = template.opsForHash().entries(RedisConstant.UNREAD_CHAT + memberId);

        long chatCount = map.values().stream().map(Object::toString).mapToLong(Long::parseLong).sum();
        long noticeCount = notice == null ? 0 : Long.parseLong(notice);
        long commentReplyCount = commentReply == null ? 0 : Long.parseLong(commentReply);
        long discussionCount = discussion == null ? 0 : Long.parseLong(discussion);
        long unreadSum = noticeCount + commentReplyCount + chatCount + discussionCount;

        return new MemberUnreadVo(noticeCount, chatCount, commentReplyCount, discussionCount, unreadSum);
    }

    private void evictBasicCache(Long memberId) {
        cacheVersionUtil.bumpAfterCommit(RedisConstant.MEMBER_BASIC_VERSION + memberId);
    }

    @Override
    public Result<Void> updateDetail(MemberDetailDto memberDetailDto) {
        Long currentUserId = UserHolder.getUserId();
        if (currentUserId == null) {
            return Result.error("请先登录");
        }
        Member member = BeanUtil.copyProperties(memberDetailDto, Member.class);
        // 强制只能修改当前登录用户的资料，防止越权修改他人资料
        member.setId(currentUserId);
        boolean result = updateById(member);
        if (result) {
            evictBasicCache(currentUserId);
            syncStrategyMemberInfo(currentUserId);
        }
        return result ? Result.success() : Result.error();
    }

    /**
     * 同步该会员攻略中的昵称/头像快照，保持与 member 表一致
     */
    private void syncStrategyMemberInfo(Long memberId) {
        if (memberId == null) return;
        Member latest = getById(memberId);
        if (latest == null) return;
        Db.lambdaUpdate(Strategy.class)
                .eq(Strategy::getMemberId, memberId)
                .set(Strategy::getMemberName, latest.getNickname())
                .set(Strategy::getMemberAvatar, latest.getAvatar())
                .update();
    }

    @Override
    public Result<String> uploadAvatar(MultipartFile file) {
        if (file == null) return Result.error(SystemConstant.AVATAR_EMPTY);
        Member member = getById(UserHolder.getUserId());
        if (member == null) {
            return Result.error("用户不存在");
        }

        String avatar = member.getAvatar();
        if (StrUtil.isNotEmpty(avatar)) {
            String fileName = avatar.substring(avatar.lastIndexOf("/") + 1);
            minioUtil.remove(fileName);
        }

        String url = minioUtil.upload(file);
        lambdaUpdate()
                .eq(Member::getId, member.getId())
                .set(Member::getAvatar, url)
                .update();
        evictBasicCache(member.getId());
        syncStrategyMemberInfo(member.getId());

        return Result.success(url);
    }

    @Override
    public List<MemberVo> pageFollow(Long current, Long targetId) {
        Long target = targetId != null ? targetId : UserHolder.getUserId();
        if (target == null) {
            return Collections.emptyList();
        }
        Long currentUserId = UserHolder.getUserId();
        long pageNo = current == null || current < 1 ? 1 : current;
        List<Long> memberIds = followService.lambdaQuery()
                .eq(Follow::getMemberId, target)
                .page(new Page<>(pageNo, SystemConstant.ROLL_PAGE_SIZE))
                .getRecords()
                .stream()
                .map(Follow::getFollowId)
                .collect(Collectors.toList());
        if (CollUtil.isEmpty(memberIds))
            return Collections.emptyList();
        return baseMapper.listFollowByIds(memberIds, currentUserId);
    }

    @Override
    public List<MemberVo> pageFans(Long current, Long targetId) {
        Long target = targetId != null ? targetId : UserHolder.getUserId();
        if (target == null) {
            return Collections.emptyList();
        }
        Long currentUserId = UserHolder.getUserId();
        long pageNo = current == null || current < 1 ? 1 : current;
        List<Long> memberIds = followService.lambdaQuery()
                .eq(Follow::getFollowId, target)
                .page(new Page<>(pageNo, SystemConstant.ROLL_PAGE_SIZE))
                .getRecords()
                .stream()
                .map(Follow::getMemberId)
                .collect(Collectors.toList());
        if (CollUtil.isEmpty(memberIds))
            return Collections.emptyList();
        return baseMapper.listFanByIds(memberIds, currentUserId);
    }

    @Override
    public MemberDetailVo getDetail() {
        Member member = getById(UserHolder.getUserId());
        if (member == null) {
            return null;
        }
        return BeanUtil.copyProperties(member, MemberDetailVo.class);
    }
}
