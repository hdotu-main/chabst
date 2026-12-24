package com.dongd.crm.service.impl;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.dongd.common.constant.RedisConstant;
import com.dongd.common.constant.SystemConstant;
import com.dongd.common.pojo.dto.crm.ChatDto;
import com.dongd.common.util.CacheVersionUtil;
import com.dongd.common.util.Result;
import com.dongd.common.util.UserHolder;
import com.dongd.crm.mapper.ChatMapper;
import com.dongd.crm.pojo.entity.Chat;
import com.dongd.crm.pojo.vo.ChatVo;
import com.dongd.crm.service.IChatService;
import com.dongd.crm.webSocket.WebSocketServer;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.List;

import static com.dongd.common.constant.SystemConstant.ROLL_PAGE_SIZE;

/**
 * <p>
 * 私聊内容表 服务实现类
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
@Service
@RequiredArgsConstructor
public class ChatServiceImpl extends ServiceImpl<ChatMapper, Chat> implements IChatService {

    private final WebSocketServer webSocketServer;
    private final StringRedisTemplate template;
    private final CacheVersionUtil cacheVersionUtil;

    @Override
    public List<ChatVo> rollPageHistory(Long targetId, Long lastId) {
        webSocketServer.syncHistory(targetId);
        List<Chat> chats = lambdaQuery()
                .and(wrapper -> wrapper
                        .eq(Chat::getMemberId, UserHolder.getUserId())
                        .eq(Chat::getTargetId, targetId)
                        .or()
                        .eq(Chat::getMemberId, targetId)
                        .eq(Chat::getTargetId, UserHolder.getUserId())
                )
                .lt(lastId != null, Chat::getId, lastId)
                .orderByDesc(Chat::getId)
                .last("limit " + ROLL_PAGE_SIZE)
                .list();
        return BeanUtil.copyToList(chats, ChatVo.class);
    }

    @Override
    public void send(ChatDto chatDto) {
        if (chatDto.getTargetId() == null || chatDto.getTargetId().equals(UserHolder.getUserId()))
            return;
        // 先更新未读数和未读缓存版本，再推送 WebSocket，保证接收方收到推送后立即查询时数据已是最新
        template.opsForHash().increment(
                RedisConstant.UNREAD_CHAT + chatDto.getTargetId(),
                UserHolder.getUserId().toString(),
                1
        );
        cacheVersionUtil.bumpAfterCommit(RedisConstant.MEMBER_UNREAD_VERSION + chatDto.getTargetId());
        webSocketServer.send(chatDto.getTargetId(), chatDto.getContent());
    }

    @Override
    public void confirm(Long targetId) {
        template.opsForHash().delete(RedisConstant.UNREAD_CHAT + UserHolder.getUserId(), targetId.toString());
        cacheVersionUtil.bumpAfterCommit(RedisConstant.MEMBER_UNREAD_VERSION + UserHolder.getUserId());
    }

    @Override
    public Result<Void> withdraw(Long targetId, Integer number) {
        if (targetId == null || number == null || number < 1) {
            return Result.error(SystemConstant.WITHDRAW_FAIL);
        }
        Boolean result = webSocketServer.withdraw(targetId, number);
        return Boolean.TRUE.equals(result) ? Result.success() : Result.error(SystemConstant.WITHDRAW_FAIL);
    }
}
