package cn.lingnan.photo.service;

import cn.lingnan.photo.entity.TpChatMsg;
import cn.lingnan.photo.vo.ChatMessageVO;
import cn.lingnan.photo.vo.ChatSessionVO;
import cn.lingnan.photo.vo.SendMessageRequest;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;

/**
* @author 86183
* @description 针对表【tp_chat_msg(聊天消息表)】的数据库操作Service
* @createDate 2026-01-12 09:06:01
*/
public interface TpChatMsgService extends IService<TpChatMsg> {

    /**
     * 发送消息
     */
    void sendMessage(Integer sendUserId, SendMessageRequest request);

    /**
     * 发送图片卡片消息
     */
    void sendImageCard(Integer sendUserId, Integer recvUserId, Integer imageId);

    /**
     * 发送订单卡片消息
     */
    void sendOrderCard(Integer sendUserId, Integer recvUserId, Integer orderId);

    /**
     * 获取聊天消息列表
     */
    IPage<ChatMessageVO> getChatMessageList(Integer userId, Integer targetUserId, 
                                           Integer pageNum, Integer pageSize);

    /**
     * 获取聊天会话列表
     */
    List<ChatSessionVO> getChatSessionList(Integer userId);

    /**
     * 标记消息为已读
     * @param userId 当前用户ID
     * @param msgId 消息ID（可选，标记单条消息）
     * @param targetUserId 对方用户ID（可选，标记与某个用户的所有未读消息）
     * @return 标记为已读的消息数量
     */
    int markAsRead(Integer userId, Long msgId, Integer targetUserId);
}
