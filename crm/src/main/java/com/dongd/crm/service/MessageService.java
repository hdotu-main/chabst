package com.dongd.crm.service;

import com.dongd.common.pojo.dto.crm.LikeDto;
import com.dongd.common.pojo.dto.crm.MessageDto;

import java.util.List;

public interface MessageService {

    List<MessageDto> rollPageLikeInfoVo(Long lastTime);

    void like(LikeDto likeDto);

    List<MessageDto> rollPageReplyInfoVo(Long lastTime);
}
