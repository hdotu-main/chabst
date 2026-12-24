package com.dongd.crm.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 当前用户未读消息数
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class MemberUnreadVo {

    /** 未读通知数 */
    private Long unreadNotice;

    /** 未读聊天数 */
    private Long unreadChat;

    /** 未读评论回复数 */
    private Long unreadCommentReply;

    /** 未读商品讨论数 */
    private Long unreadDiscussion;

    /** 未读总数 */
    private Long unreadSum;
}
