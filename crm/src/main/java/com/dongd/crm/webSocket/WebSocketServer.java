package com.dongd.crm.webSocket;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.extension.toolkit.Db;
import com.dongd.common.constant.RedisConstant;
import com.dongd.common.util.JwtUtil;
import com.dongd.common.util.UserHolder;
import com.dongd.crm.pojo.entity.Chat;
import jakarta.websocket.CloseReason;
import jakarta.websocket.OnClose;
import jakarta.websocket.OnMessage;
import jakarta.websocket.OnOpen;
import jakarta.websocket.Session;
import jakarta.websocket.server.ServerEndpoint;
import lombok.Synchronized;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

@Slf4j
@Component
@ServerEndpoint("/webSocket")
public class WebSocketServer {

    private static final Map<Long, Session> sessionMap = new ConcurrentHashMap<>();
    private static final Map<Long, List<Chat>> chatMap = new HashMap<>();
    private static final Map<Session, Long> sessionToMemberMap = new HashMap<>();

    private static ApplicationContext applicationContext;

    @Autowired
    public void setApplicationContext(ApplicationContext applicationContext) {
        WebSocketServer.applicationContext = applicationContext;
    }

    public WebSocketServer() {
    }

    @OnOpen
    public void onOpen(Session session) {
        List<String> tokenList = session.getRequestParameterMap().get("token");
        if (CollUtil.isEmpty(tokenList)) {
            log.warn("WebSocket连接失败: token为空");
            return;
        }
        try {
            JwtUtil jwtUtil = applicationContext.getBean(JwtUtil.class);
            String token = tokenList.get(0);
            Long memberId = jwtUtil.getUserId(token);
            if (memberId == null) {
                log.warn("WebSocket连接失败: 无法解析memberId");
                return;
            }
            // 单点登录校验：Token 必须是当前账号最新有效的会话
            StringRedisTemplate redis = applicationContext.getBean(StringRedisTemplate.class);
            String activeTokenId = redis.opsForValue().get(RedisConstant.SSO_TOKEN + "user:" + memberId);
            if (activeTokenId == null || !activeTokenId.equals(jwtUtil.getTokenId(token))) {
                log.warn("WebSocket连接失败: 会话已失效或被其他终端顶替, userId={}", memberId);
                session.close();
                return;
            }
            sessionMap.put(memberId, session);
            sessionToMemberMap.put(session, memberId);
            chatMap.put(memberId, new ArrayList<>());
            log.info("WebSocket连接成功 - 用户{}", memberId);
        } catch (Exception e) {
            log.error("WebSocket连接处理异常", e);
        }
    }

    @OnMessage
    public void onMessage(String message, Session session) {
        Long memberId = sessionToMemberMap.get(session);
        log.debug("收到用户{}的WebSocket消息: {}", memberId, message);

        // 处理心跳消息
        if (message.contains("heartbeat")) {
            log.debug("收到用户{}的心跳", memberId);
            return;
        }
    }

    @OnClose
    public void onClose(Session session) {
        Long memberId = sessionToMemberMap.get(session);
        if (memberId != null) {
            // 仅移除当前连接，避免误删该账号新建立的会话
            sessionMap.remove(memberId, session);
            sessionToMemberMap.remove(session);
            List<Chat> chats = chatMap.get(memberId);
            chatMap.remove(memberId);
            log.info("用户{}断开WebSocket连接", memberId);
            if (CollUtil.isNotEmpty(chats)) {
                Db.saveBatch(chats);
            }
        }
    }

    public void send(Long targetId, String message) {
        Long memberId = UserHolder.getUserId();
        // 先写入内存待落库列表，再通知接收方，避免接收方收到推送后立即查询时还查不到这条消息
        // 如果用户没有建立WebSocket连接，chatMap中没有该用户的entry，需要初始化
        List<Chat> chatContents = chatMap.computeIfAbsent(memberId, k -> new ArrayList<>());
        LocalDateTime createTime = LocalDateTime.now();
        Chat chat = new Chat();
        chat.setCreateTime(createTime);
        chat.setMemberId(memberId);
        chat.setTargetId(targetId);
        chat.setContent(message);
        chatContents.add(chat);

        // 把该会话最新的消息快照写入 Redis，供接收方按会话id实时查询时直接读取
        saveLastMessage(memberId, targetId, message, createTime);

        Session session = sessionMap.get(targetId);
        if (session != null) {
            // 构造 JSON 格式的消息发送给前端
            Map<String, Object> msgMap = new HashMap<>();
            msgMap.put("type", "chat");
            msgMap.put("content", message);
            msgMap.put("memberId", memberId);
            session.getAsyncRemote().sendText(JSONUtil.toJsonStr(msgMap));
        }
    }

    /**
     * 写入双方会话的最新一条消息快照
     */
    public void saveLastMessage(Long memberId, Long targetId, String content, LocalDateTime createTime) {
        try {
            StringRedisTemplate redis = applicationContext.getBean(StringRedisTemplate.class);
            Map<String, Object> snapshot = new HashMap<>();
            snapshot.put("content", content);
            snapshot.put("createTime", createTime.toString());
            String json = JSONUtil.toJsonStr(snapshot);
            redis.opsForHash().put(RedisConstant.CHAT_LAST + memberId, targetId.toString(), json);
            redis.opsForHash().put(RedisConstant.CHAT_LAST + targetId, memberId.toString(), json);
            redis.expire(RedisConstant.CHAT_LAST + memberId, RedisConstant.CHAT_LAST_TTL, TimeUnit.DAYS);
            redis.expire(RedisConstant.CHAT_LAST + targetId, RedisConstant.CHAT_LAST_TTL, TimeUnit.DAYS);
        } catch (Exception e) {
            log.warn("写入会话最新消息缓存失败, memberId={}, targetId={}: {}", memberId, targetId, e.getMessage());
        }
    }

    /**
     * 清除双方会话的最新消息快照（消息撤回后回退到数据库查询）
     */
    private void clearLastMessage(Long memberId, Long targetId) {
        try {
            StringRedisTemplate redis = applicationContext.getBean(StringRedisTemplate.class);
            redis.opsForHash().delete(RedisConstant.CHAT_LAST + memberId, targetId.toString());
            redis.opsForHash().delete(RedisConstant.CHAT_LAST + targetId, memberId.toString());
        } catch (Exception e) {
            log.warn("清除会话最新消息缓存失败, memberId={}, targetId={}: {}", memberId, targetId, e.getMessage());
        }
    }

    @Synchronized
    public void syncHistory(Long targetId) {
        List<Chat> targetChat = chatMap.get(targetId);
        List<Chat> userChat = chatMap.get(UserHolder.getUserId());
        List<Chat> chatList = new ArrayList<>();

        if (CollUtil.isNotEmpty(userChat))
            chatList.addAll(userChat);
        if (CollUtil.isNotEmpty(targetChat))
            chatList.addAll(targetChat);
        if (CollUtil.isEmpty(chatList))
            return;

        List<Chat> chats = chatList
                .stream()
                .filter(item -> item.getTargetId().equals(UserHolder.getUserId()) || item.getTargetId().equals(targetId))
                .toList();
        Db.saveBatch(chats);

        if (CollUtil.isNotEmpty(targetChat))
            targetChat.removeAll(chats);
        if (CollUtil.isNotEmpty(userChat))
            userChat.removeAll(chats);
    }

    @Synchronized
    public void syncHistory(List<Long> targetIds) {
        if (CollUtil.isEmpty(targetIds)) return;
        Long memberId = UserHolder.getUserId();
        List<Chat> chatList = new ArrayList<>();
        List<List<Chat>> oriChatList = new ArrayList<>();
        List<List<Chat>> remChatList = new ArrayList<>();

        targetIds.forEach(targetId -> {
            List<Chat> targetChats = chatMap.get(targetId);
            if (CollUtil.isNotEmpty(targetChats)) {
                oriChatList.add(targetChats);
                targetChats = targetChats.stream()
                        .filter(item -> item.getTargetId().equals(memberId) || item.getMemberId().equals(memberId))
                        .toList();
                chatList.addAll(targetChats);
                remChatList.add(targetChats);
            }
        });

        List<Chat> userChat = chatMap.get(memberId);
        if (CollUtil.isNotEmpty(userChat)) {
            userChat = userChat
                    .stream()
                    .filter(item -> item.getTargetId().equals(memberId) || item.getMemberId().equals(memberId))
                    .toList();
        }

        if (CollUtil.isNotEmpty(userChat))
            chatList.addAll(userChat);
        if (CollUtil.isNotEmpty(chatList))
            Db.saveBatch(chatList);

        if (CollUtil.isNotEmpty(userChat))
            chatMap.get(memberId).removeAll(userChat);

        for (int i = 0; i < oriChatList.size(); i++) {
            oriChatList.get(i).removeAll(remChatList.get(i));
        }
    }

    public Boolean withdraw(Long targetId, Integer number) {
        Long memberId = UserHolder.getUserId();
        List<Chat> chatList = chatMap.get(memberId);

        // 如果用户没有建立WebSocket连接，直接从数据库操作
        if (CollUtil.isEmpty(chatList)) {
            // 先查询出要删除的消息
            List<Chat> chatsToDelete = Db.lambdaQuery(Chat.class)
                    .eq(Chat::getMemberId, memberId)
                    .eq(Chat::getTargetId, targetId)
                    .gt(Chat::getCreateTime, LocalDateTime.now().minusMinutes(2))
                    .orderByDesc(Chat::getCreateTime)
                    .last("limit 1 offset " + (number - 1))
                    .list();
            // 再删除
            if (CollUtil.isNotEmpty(chatsToDelete)) {
                Db.lambdaUpdate(Chat.class)
                        .eq(Chat::getId, chatsToDelete.get(0).getId())
                        .remove();
                clearLastMessage(memberId, targetId);
                return true;
            }
            return false;
        }

        List<Chat> chats = new ArrayList<>(
                chatList.stream()
                        .filter(item -> item.getTargetId().equals(targetId))
                        .toList()
        );

        try {
            Chat chat = chats.get(chats.size() - number);
            if (chat.getCreateTime().plusMinutes(2).isBefore(LocalDateTime.now())) {
                return false;
            } else {
                chatList.remove(chat);
                clearLastMessage(memberId, targetId);
                refreshWeb(targetId);
                return true;
            }
        } catch (Exception e) {
            number -= chats.size();
            if (number < 1) {
                return false;
            }
            List<Chat> dbChats = Db.lambdaQuery(Chat.class)
                    .eq(Chat::getMemberId, UserHolder.getUserId())
                    .eq(Chat::getTargetId, targetId)
                    .gt(Chat::getCreateTime, LocalDateTime.now().minusMinutes(2))
                    .orderByDesc(Chat::getCreateTime)
                    .last("limit 1 offset " + (number - 1))
                    .list();
            if (dbChats.isEmpty()) {
                return false;
            }
            boolean result = Db.lambdaUpdate(Chat.class)
                    .eq(Chat::getId, dbChats.get(0).getId())
                    .remove();
            if (result) {
                clearLastMessage(memberId, targetId);
                refreshWeb(targetId);
            }
            return result;
        }
    }

    /**
     * 主动踢下线：向该用户当前在线终端推送下线通知并关闭连接
     */
    public static void kick(Long memberId, String message) {
        if (memberId == null) {
            return;
        }
        Session session = sessionMap.remove(memberId);
        if (session == null) {
            return;
        }
        try {
            if (session.isOpen()) {
                Map<String, Object> msgMap = new HashMap<>();
                msgMap.put("type", "kicked");
                msgMap.put("content", message);
                session.getBasicRemote().sendText(JSONUtil.toJsonStr(msgMap));
            }
        } catch (Exception e) {
            log.warn("推送下线通知失败, userId={}: {}", memberId, e.getMessage());
        } finally {
            try {
                session.close(new CloseReason(CloseReason.CloseCodes.VIOLATED_POLICY, "kicked"));
            } catch (Exception ignored) {
                // 连接可能已关闭
            }
        }
    }

    private void refreshWeb(Long targetId) {
        Map<String, Object> map = new HashMap<>();
        map.put("type", "system");
        map.put("content", "refresh");
        Session session = sessionMap.get(targetId);
        if (session == null) return;
        session.getAsyncRemote().sendText(JSONUtil.toJsonStr(map));
    }
}
