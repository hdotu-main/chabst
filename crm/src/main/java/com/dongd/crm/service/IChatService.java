package com.dongd.crm.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.dongd.common.pojo.dto.crm.ChatDto;
import com.dongd.common.util.Result;
import com.dongd.crm.pojo.entity.Chat;
import com.dongd.crm.pojo.vo.ChatVo;

import java.util.List;

/**
 * <p>
 * 私聊内容表 服务类
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
public interface IChatService extends IService<Chat> {

    List<ChatVo> rollPageHistory(Long targetId, Long lastId);

    void send(ChatDto chatDto);

    Result<Void> withdraw(Long targetId, Integer number);

    void confirm(Long targetId);
}
