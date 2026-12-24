package com.dongd.ai.agent.service;

import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import org.springframework.ai.chat.memory.ChatMemoryRepository;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * <p>
 * 基于 Redis 的聊天记忆存储,按会话(conversationId)隔离
 * </p>
 *
 * @author Ascence
 */
public class RedisChatMemoryRepository implements ChatMemoryRepository {

    private static final String KEY_PREFIX = "ai:cs:memory:";

    private static final long EXPIRE_HOURS = 24;

    private final StringRedisTemplate redisTemplate;

    public RedisChatMemoryRepository(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    @Override
    public List<String> findConversationIds() {
        Set<String> keys = redisTemplate.keys(KEY_PREFIX + "*");
        if (keys == null) {
            return List.of();
        }
        return keys.stream().map(k -> k.substring(KEY_PREFIX.length())).toList();
    }

    @Override
    public List<Message> findByConversationId(String conversationId) {
        String json = redisTemplate.opsForValue().get(key(conversationId));
        if (json == null || json.isBlank()) {
            return List.of();
        }

        JSONArray array = JSONUtil.parseArray(json);
        List<Message> messages = new ArrayList<>(array.size());
        for (int i = 0; i < array.size(); i++) {
            JSONObject obj = array.getJSONObject(i);
            messages.add(toMessage(obj.getStr("type"), obj.getStr("content")));
        }
        return messages;
    }

    @Override
    public void saveAll(String conversationId, List<Message> messages) {
        List<Map<String, String>> stored = new ArrayList<>(messages.size());
        for (Message message : messages) {
            Map<String, String> item = new LinkedHashMap<>();
            item.put("type", message.getMessageType().getValue());
            String text = message.getText();
            item.put("content", text == null ? "" : text);
            stored.add(item);
        }
        redisTemplate.opsForValue().set(key(conversationId), JSONUtil.toJsonStr(stored), Duration.ofHours(EXPIRE_HOURS));
    }

    @Override
    public void deleteByConversationId(String conversationId) {
        redisTemplate.delete(key(conversationId));
    }

    private String key(String conversationId) {
        return KEY_PREFIX + conversationId;
    }

    private static Message toMessage(String type, String content) {
        if ("assistant".equals(type)) {
            return new AssistantMessage(content);
        }
        if ("system".equals(type)) {
            return new SystemMessage(content == null ? "" : content);
        }
        return new UserMessage(content == null ? "" : content);
    }
}
