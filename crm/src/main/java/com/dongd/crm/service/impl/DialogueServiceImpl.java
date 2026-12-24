package com.dongd.crm.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.dongd.common.constant.RedisConstant;
import com.dongd.common.util.UserHolder;
import com.dongd.crm.mapper.DialogueMapper;
import com.dongd.crm.pojo.entity.Dialogue;
import com.dongd.crm.pojo.vo.DialogueVo;
import com.dongd.crm.service.IDialogueService;
import com.dongd.crm.webSocket.WebSocketServer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * <p>
 * 私聊表 服务实现类
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DialogueServiceImpl extends ServiceImpl<DialogueMapper, Dialogue> implements IDialogueService {

    private final WebSocketServer webSocketServer;
    private final DialogueMapper dialogueMapper;
    private final StringRedisTemplate template;

    @Override
    public List<DialogueVo> rollPageDialogue(Long lastDialogueId) {
        List<Long> targetIds = lambdaQuery()
                .eq(Dialogue::getMemberId, UserHolder.getUserId())
                .or()
                .eq(Dialogue::getTargetId, UserHolder.getUserId())
                .list()
                .stream()
                .map(item -> item.getMemberId().equals(UserHolder.getUserId()) ? item.getTargetId() : item.getMemberId())
                .toList();

        webSocketServer.syncHistory(targetIds);
        List<DialogueVo> dialogueVOS = dialogueMapper.rollPageDialogue(UserHolder.getUserId(), lastDialogueId);
        dialogueVOS.forEach(dialogueVo -> dialogueVo.setUnreadCount(0L));
        Map<Object, Object> map = template.opsForHash().entries(RedisConstant.UNREAD_CHAT + UserHolder.getUserId());

        if (CollUtil.isNotEmpty(map)) {
            dialogueVOS.forEach(dialogueVo -> {
                Object count = map.get(dialogueVo.getTargetId().toString());
                if (count != null)
                    dialogueVo.setUnreadCount(Long.parseLong(count.toString()));
            });
        }

        return dialogueVOS;
    }

    @Override
    public DialogueVo getDialogue(Long targetId) {
        Long userId = UserHolder.getUserId();
        if (targetId == null || userId.equals(targetId)) return null;

        // 1. 会话元信息（dialogue id、对方昵称头像）优先读 Redis 缓存
        String metaKey = buildMetaKey(userId, targetId);
        DialogueVo dialogueVo = readMetaCache(metaKey);
        if (dialogueVo == null) {
            dialogueVo = dialogueMapper.getDialogueMeta(userId, targetId);
            if (dialogueVo == null) return null;
            writeMetaCache(metaKey, dialogueVo);
        }

        // 2. 最新消息（内容、时间）直接从 Redis 快照读取，避免每次收到消息都写库、查库
        boolean snapshotHit = readLastMessage(userId, targetId, dialogueVo);
        if (!snapshotHit) {
            // 快照缺失（如历史会话、缓存过期/清理、消息撤回后），回退数据库并同步内存中未落库的记录
            webSocketServer.syncHistory(targetId);
            DialogueVo dbVo = dialogueMapper.getDialogue(userId, targetId);
            if (dbVo != null) {
                dialogueVo.setContent(dbVo.getContent());
                dialogueVo.setCreateTime(dbVo.getCreateTime());
                if (dbVo.getContent() != null && dbVo.getCreateTime() != null) {
                    webSocketServer.saveLastMessage(userId, targetId, dbVo.getContent(), dbVo.getCreateTime());
                }
            }
        }

        // 3. 未读数从 Redis Hash 读取
        dialogueVo.setUnreadCount(readUnreadCount(userId, targetId));
        return dialogueVo;
    }

    private String buildMetaKey(Long userId, Long targetId) {
        String version = null;
        try {
            version = template.opsForValue().get(RedisConstant.MEMBER_BASIC_VERSION + targetId);
        } catch (Exception e) {
            log.warn("获取会员基本信息缓存版本失败, memberId={}: {}", targetId, e.getMessage());
        }
        if (StrUtil.isBlank(version)) {
            version = "0";
        }
        return RedisConstant.DIALOGUE_META + userId + ":" + targetId + ":" + version;
    }

    private DialogueVo readMetaCache(String metaKey) {
        try {
            String json = template.opsForValue().get(metaKey);
            if (StrUtil.isBlank(json)) return null;
            return JSONUtil.toBean(json, DialogueVo.class);
        } catch (Exception e) {
            log.warn("读取会话元信息缓存失败, key={}: {}", metaKey, e.getMessage());
            return null;
        }
    }

    private void writeMetaCache(String metaKey, DialogueVo dialogueVo) {
        try {
            template.opsForValue().set(metaKey, JSONUtil.toJsonStr(dialogueVo),
                    RedisConstant.DIALOGUE_META_TTL, TimeUnit.MINUTES);
        } catch (Exception e) {
            log.warn("写入会话元信息缓存失败, key={}: {}", metaKey, e.getMessage());
        }
    }

    private boolean readLastMessage(Long userId, Long targetId, DialogueVo dialogueVo) {
        try {
            Object snapshot = template.opsForHash().get(RedisConstant.CHAT_LAST + userId, targetId.toString());
            if (snapshot == null) return false;
            JSONObject json = JSONUtil.parseObj(snapshot.toString());
            dialogueVo.setContent(json.getStr("content"));
            String createTime = json.getStr("createTime");
            if (StrUtil.isNotBlank(createTime)) {
                dialogueVo.setCreateTime(LocalDateTime.parse(createTime));
            }
            return true;
        } catch (Exception e) {
            log.warn("读取会话最新消息缓存失败, userId={}, targetId={}: {}", userId, targetId, e.getMessage());
            return false;
        }
    }

    private Long readUnreadCount(Long userId, Long targetId) {
        try {
            Object count = template.opsForHash().get(RedisConstant.UNREAD_CHAT + userId, targetId.toString());
            return count == null ? 0L : Long.parseLong(count.toString());
        } catch (Exception e) {
            log.warn("读取聊天未读数失败, userId={}, targetId={}: {}", userId, targetId, e.getMessage());
            return 0L;
        }
    }

    @Override
    public void addDialogue(Long targetId) {
        Long memberId = UserHolder.getUserId();
        if (memberId.equals(targetId)) return;
        try {
            save(new Dialogue(null, memberId, targetId));
        } catch (Exception e) {
        }
    }
}
