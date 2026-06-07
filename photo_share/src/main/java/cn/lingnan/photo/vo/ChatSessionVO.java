package cn.lingnan.photo.vo;

import lombok.Data;

/**
 * 聊天会话VO
 */
@Data
public class ChatSessionVO {
    /**
     * 对方用户ID
     */
    private Integer userId;

    /**
     * 对方用户名
     */
    private String username;

    /**
     * 对方头像
     */
    private String avatar;

    /**
     * 最后一条消息内容
     */
    private String lastMessage;

    /**
     * 最后一条消息类型（0=文字，1=图片卡片，2=订单卡片）
     */
    private Integer lastMsgType;

    /**
     * 最后一条消息时间
     */
    private String lastMessageTime;

    /**
     * 未读消息数
     */
    private Integer unreadCount;
}

