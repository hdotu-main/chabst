package com.dongd.crm.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dongd.crm.pojo.entity.Dialogue;
import com.dongd.crm.pojo.vo.DialogueVo;

import java.util.List;

public interface DialogueMapper extends BaseMapper<Dialogue> {

    List<DialogueVo> rollPageDialogue(Long userId, Long lastDialogueId);

    DialogueVo getDialogue(Long userId, Long targetId);

    DialogueVo getDialogueMeta(Long userId, Long targetId);
}
