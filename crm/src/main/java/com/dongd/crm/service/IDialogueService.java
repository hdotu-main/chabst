package com.dongd.crm.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.dongd.crm.pojo.entity.Dialogue;
import com.dongd.crm.pojo.vo.DialogueVo;

import java.util.List;

/**
 * <p>
 * 私聊表 服务类
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
public interface IDialogueService extends IService<Dialogue> {

    List<DialogueVo> rollPageDialogue(Long current);

    DialogueVo getDialogue(Long targetId);

    void addDialogue(Long targetId);
}
