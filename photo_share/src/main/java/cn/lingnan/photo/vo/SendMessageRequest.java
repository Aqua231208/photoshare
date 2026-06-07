package cn.lingnan.photo.vo;

import lombok.Data;

/**
 * 发送消息请求VO
 */
@Data
public class SendMessageRequest {
    /**
     * 接收者用户ID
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
}

