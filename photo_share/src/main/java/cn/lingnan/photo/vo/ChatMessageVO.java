package cn.lingnan.photo.vo;

import lombok.Data;

/**
 * 聊天消息VO
 */
@Data
public class ChatMessageVO {
    /**
     * 消息ID
     */
    private Long msgId;

    /**
     * 发送者ID
     */
    private Integer sendUserId;

    /**
     * 发送者用户名
     */
    private String sendUsername;

    /**
     * 发送者头像
     */
    private String sendAvatar;

    /**
     * 接收者ID
     */
    private Integer recvUserId;

    /**
     * 消息类型（0=文字，1=图片卡片，2=订单卡片）
     */
    private Integer msgType;

    /**
     * 消息内容（文字消息存内容，卡片消息存JSON格式数据）
     */
    private String content;

    /**
     * 关联ID（图片卡片存image_id，订单卡片存order_id）
     */
    private Integer relateId;

    /**
     * 是否已读（0=未读，1=已读）
     */
    private Integer isRead;

    /**
     * 发送时间
     */
    private String sendTime;
}

