package cn.lingnan.photo.service.impl;

import cn.lingnan.photo.entity.TpChatMsg;
import cn.lingnan.photo.entity.TpImage;
import cn.lingnan.photo.entity.TpUser;
import cn.lingnan.photo.exception.BusinessException;
import cn.lingnan.photo.mapper.TpChatMsgMapper;
import cn.lingnan.photo.service.TpChatMsgService;
import cn.lingnan.photo.service.TpImageService;
import cn.lingnan.photo.service.TpUserService;
import cn.lingnan.photo.util.ResultCodeEnum;
import cn.lingnan.photo.vo.ChatMessageVO;
import cn.lingnan.photo.vo.ChatSessionVO;
import cn.lingnan.photo.vo.SendMessageRequest;
import cn.lingnan.photo.websocket.ChatWebSocketServer;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
import cn.lingnan.photo.mapper.TpOrderMapper;

import java.text.SimpleDateFormat;
import java.util.*;
import java.util.stream.Collectors;

/**
* @author 86183
* @description 针对表【tp_chat_msg(聊天消息表)】的数据库操作Service实现
* @createDate 2026-01-12 09:06:01
*/
@Slf4j
@Service
public class TpChatMsgServiceImpl extends ServiceImpl<TpChatMsgMapper, TpChatMsg>
    implements TpChatMsgService{

    @Autowired
    private TpUserService userService;

    @Autowired
    private TpImageService imageService;

    @Autowired
    private TpOrderMapper orderMapper;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void sendMessage(Integer sendUserId, SendMessageRequest request) {
        // 1. 参数验证
        if (request.getRecvUserId() == null) {
            throw new BusinessException(ResultCodeEnum.PARAM_ERROR, "接收者ID不能为空");
        }
        if (request.getMsgType() == null) {
            throw new BusinessException(ResultCodeEnum.PARAM_ERROR, "消息类型不能为空");
        }
        if (request.getMsgType() < 0 || request.getMsgType() > 2) {
            throw new BusinessException(ResultCodeEnum.PARAM_ERROR, "消息类型错误（0=文字，1=图片卡片，2=订单卡片）");
        }

        // 2. 验证接收者是否存在
        TpUser recvUser = userService.getById(request.getRecvUserId());
        if (recvUser == null || recvUser.getIsDeleted() == 1) {
            throw new BusinessException(ResultCodeEnum.NOT_FOUND, "接收者不存在");
        }

        // 3. 不能给自己发消息
        if (sendUserId.equals(request.getRecvUserId())) {
            throw new BusinessException(ResultCodeEnum.PARAM_ERROR, "不能给自己发消息");
        }

        // 4. 根据消息类型验证内容
        String content = request.getContent();
        Integer relateId = request.getRelateId();

        if (request.getMsgType() == 0) {
            // 文字消息
            if (content == null || content.trim().isEmpty()) {
                throw new BusinessException(ResultCodeEnum.PARAM_ERROR, "消息内容不能为空");
            }
            if (content.length() > 500) {
                throw new BusinessException(ResultCodeEnum.PARAM_ERROR, "消息内容不能超过500字");
            }
        } else if (request.getMsgType() == 1) {
            // 图片卡片
            if (relateId == null) {
                throw new BusinessException(ResultCodeEnum.PARAM_ERROR, "图片ID不能为空");
            }
            TpImage image = imageService.getById(relateId);
            if (image == null || image.getIsDeleted() == 1) {
                throw new BusinessException(ResultCodeEnum.NOT_FOUND, "图片不存在");
            }
            // 构建图片卡片JSON
            try {
                Map<String, Object> cardData = new HashMap<>();
                cardData.put("imageId", image.getId());
                cardData.put("thumbUrl", image.getThumbUrl());
                cardData.put("title", image.getTitle());
                cardData.put("price", image.getPrice());
                content = objectMapper.writeValueAsString(cardData);
            } catch (Exception e) {
                throw new BusinessException(ResultCodeEnum.SERVER_ERROR, "构建图片卡片失败");
            }
        } else if (request.getMsgType() == 2) {
            // 订单卡片
            if (relateId == null) {
                throw new BusinessException(ResultCodeEnum.PARAM_ERROR, "订单ID不能为空");
            }
            cn.lingnan.photo.entity.TpOrder order = orderMapper.selectById(relateId);
            if (order == null || order.getIsDeleted() == 1) {
                throw new BusinessException(ResultCodeEnum.NOT_FOUND, "订单不存在");
            }
            // 构建订单卡片JSON
            try {
                Map<String, Object> cardData = new HashMap<>();
                cardData.put("orderId", order.getId());
                cardData.put("orderNo", order.getOrderNo());
                cardData.put("amount", order.getAmount());
                cardData.put("orderStatus", order.getOrderStatus());
                content = objectMapper.writeValueAsString(cardData);
            } catch (Exception e) {
                throw new BusinessException(ResultCodeEnum.SERVER_ERROR, "构建订单卡片失败");
            }
        }

        // 5. 保存消息
        TpChatMsg chatMsg = new TpChatMsg();
        chatMsg.setSendUserId(sendUserId);
        chatMsg.setRecvUserId(request.getRecvUserId());
        chatMsg.setMsgType(request.getMsgType());
        chatMsg.setContent(content);
        chatMsg.setRelateId(relateId);
        chatMsg.setIsRead(0); // 未读
        chatMsg.setSendTime(new Date());
        chatMsg.setIsDeleted(0);
        this.save(chatMsg);

        // 6. 推送实时消息通知给接收者
        try {
            // 获取发送者信息
            TpUser sendUser = userService.getById(sendUserId);
            
            // 构建ChatMessageVO
            ChatMessageVO messageVO = new ChatMessageVO();
            messageVO.setMsgId(chatMsg.getId());
            messageVO.setSendUserId(sendUserId);
            messageVO.setRecvUserId(request.getRecvUserId());
            messageVO.setMsgType(request.getMsgType());
            messageVO.setContent(content);
            messageVO.setRelateId(relateId);
            messageVO.setIsRead(0);
            if (sendUser != null) {
                messageVO.setSendUsername(sendUser.getUsername());
                messageVO.setSendAvatar(sendUser.getAvatar());
            }
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            messageVO.setSendTime(sdf.format(chatMsg.getSendTime()));

            // 推送新消息给接收者
            ChatWebSocketServer.pushNewMessage(request.getRecvUserId(), messageVO);

            // 更新接收者的未读消息数量
            updateUnreadCount(request.getRecvUserId());
        } catch (Exception e) {
            // 推送失败不影响消息发送，只记录日志
            log.error("推送实时消息通知失败：sendUserId={}, recvUserId={}", sendUserId, request.getRecvUserId(), e);
        }
    }

    @Override
    public void sendImageCard(Integer sendUserId, Integer recvUserId, Integer imageId) {
        SendMessageRequest request = new SendMessageRequest();
        request.setRecvUserId(recvUserId);
        request.setMsgType(1); // 图片卡片
        request.setRelateId(imageId);
        sendMessage(sendUserId, request);
    }

    @Override
    public void sendOrderCard(Integer sendUserId, Integer recvUserId, Integer orderId) {
        SendMessageRequest request = new SendMessageRequest();
        request.setRecvUserId(recvUserId);
        request.setMsgType(2); // 订单卡片
        request.setRelateId(orderId);
        sendMessage(sendUserId, request);
    }

    @Override
    public IPage<ChatMessageVO> getChatMessageList(Integer userId, Integer targetUserId,
                                                    Integer pageNum, Integer pageSize) {
        // 1. 参数验证
        if (targetUserId == null) {
            throw new BusinessException(ResultCodeEnum.PARAM_ERROR, "对方用户ID不能为空");
        }

        // 2. 验证对方用户是否存在
        TpUser targetUser = userService.getById(targetUserId);
        if (targetUser == null || targetUser.getIsDeleted() == 1) {
            throw new BusinessException(ResultCodeEnum.NOT_FOUND, "对方用户不存在");
        }

        // 3. 查询双方的消息（发送给对方的或对方发送给我的）
        LambdaQueryWrapper<TpChatMsg> wrapper = new LambdaQueryWrapper<>();
        wrapper.and(w -> w.and(w1 -> w1.eq(TpChatMsg::getSendUserId, userId)
                        .eq(TpChatMsg::getRecvUserId, targetUserId))
                .or(w2 -> w2.eq(TpChatMsg::getSendUserId, targetUserId)
                        .eq(TpChatMsg::getRecvUserId, userId)));
        wrapper.eq(TpChatMsg::getIsDeleted, 0);
        wrapper.orderByDesc(TpChatMsg::getSendTime);

        // 4. 分页查询
        Page<TpChatMsg> page = new Page<>(pageNum, pageSize);
        IPage<TpChatMsg> msgPage = this.page(page, wrapper);

        // 5. 获取发送者和接收者信息
        TpUser sendUser = userService.getById(userId);
        TpUser recvUser = userService.getById(targetUserId);

        // 6. 转换为VO
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        List<ChatMessageVO> messageList = msgPage.getRecords().stream().map(msg -> {
            ChatMessageVO vo = new ChatMessageVO();
            vo.setMsgId(msg.getId());
            vo.setSendUserId(msg.getSendUserId());
            vo.setRecvUserId(msg.getRecvUserId());
            vo.setMsgType(msg.getMsgType());
            vo.setContent(msg.getContent());
            vo.setRelateId(msg.getRelateId());
            vo.setIsRead(msg.getIsRead());

            // 设置发送者信息
            if (msg.getSendUserId().equals(userId)) {
                vo.setSendUsername(sendUser.getUsername());
                vo.setSendAvatar(sendUser.getAvatar());
            } else {
                vo.setSendUsername(recvUser.getUsername());
                vo.setSendAvatar(recvUser.getAvatar());
            }

            if (msg.getSendTime() != null) {
                vo.setSendTime(sdf.format(msg.getSendTime()));
            }

            return vo;
        }).collect(Collectors.toList());

        // 7. 构建分页响应
        Page<ChatMessageVO> voPage = new Page<>(pageNum, pageSize);
        voPage.setTotal(msgPage.getTotal());
        voPage.setPages(msgPage.getPages());
        voPage.setRecords(messageList);

        return voPage;
    }

    @Override
    public List<ChatSessionVO> getChatSessionList(Integer userId) {
        // 1. 查询所有与当前用户相关的消息（发送的或接收的）
        LambdaQueryWrapper<TpChatMsg> wrapper = new LambdaQueryWrapper<>();
        wrapper.and(w -> w.eq(TpChatMsg::getSendUserId, userId)
                .or()
                .eq(TpChatMsg::getRecvUserId, userId));
        wrapper.eq(TpChatMsg::getIsDeleted, 0);
        wrapper.orderByDesc(TpChatMsg::getSendTime);
        List<TpChatMsg> allMessages = this.list(wrapper);

        // 2. 按对方用户分组，获取每个会话的最后一条消息
        Map<Integer, TpChatMsg> sessionMap = new HashMap<>();
        Map<Integer, Integer> unreadCountMap = new HashMap<>();

        for (TpChatMsg msg : allMessages) {
            Integer otherUserId;
            if (msg.getSendUserId().equals(userId)) {
                otherUserId = msg.getRecvUserId();
            } else {
                otherUserId = msg.getSendUserId();
                // 统计未读消息数（接收的消息且未读）
                if (msg.getIsRead() == 0) {
                    unreadCountMap.put(otherUserId, unreadCountMap.getOrDefault(otherUserId, 0) + 1);
                }
            }

            // 保存每个会话的最后一条消息（按时间倒序，第一条就是最新的）
            if (!sessionMap.containsKey(otherUserId)) {
                sessionMap.put(otherUserId, msg);
            }
        }

        // 3. 构建会话列表
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        List<ChatSessionVO> sessionList = new ArrayList<>();

        for (Map.Entry<Integer, TpChatMsg> entry : sessionMap.entrySet()) {
            Integer otherUserId = entry.getKey();
            TpChatMsg lastMsg = entry.getValue();

            TpUser otherUser = userService.getById(otherUserId);
            if (otherUser == null || otherUser.getIsDeleted() == 1) {
                continue;
            }

            ChatSessionVO session = new ChatSessionVO();
            session.setUserId(otherUser.getId());
            session.setUsername(otherUser.getUsername());
            session.setAvatar(otherUser.getAvatar());
            session.setLastMsgType(lastMsg.getMsgType());

            // 设置最后一条消息内容
            if (lastMsg.getMsgType() == 0) {
                // 文字消息
                session.setLastMessage(lastMsg.getContent());
            } else if (lastMsg.getMsgType() == 1) {
                session.setLastMessage("[图片卡片]");
            } else if (lastMsg.getMsgType() == 2) {
                session.setLastMessage("[订单卡片]");
            }

            if (lastMsg.getSendTime() != null) {
                session.setLastMessageTime(sdf.format(lastMsg.getSendTime()));
            }

            session.setUnreadCount(unreadCountMap.getOrDefault(otherUserId, 0));

            sessionList.add(session);
        }

        // 4. 按最后消息时间倒序排序
        sessionList.sort((a, b) -> {
            if (a.getLastMessageTime() == null) return 1;
            if (b.getLastMessageTime() == null) return -1;
            return b.getLastMessageTime().compareTo(a.getLastMessageTime());
        });

        return sessionList;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int markAsRead(Integer userId, Long msgId, Integer targetUserId) {
        // 1. 参数验证
        if (msgId == null && targetUserId == null) {
            throw new BusinessException(ResultCodeEnum.PARAM_ERROR, "消息ID或对方用户ID不能同时为空");
        }

        LambdaQueryWrapper<TpChatMsg> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(TpChatMsg::getIsDeleted, 0);

        if (msgId != null) {
            // 2. 标记单条消息为已读
            wrapper.eq(TpChatMsg::getId, msgId);
            wrapper.eq(TpChatMsg::getRecvUserId, userId);
            
            List<TpChatMsg> messages = this.list(wrapper);
            if (messages.isEmpty()) {
                throw new BusinessException(ResultCodeEnum.NOT_FOUND, "消息不存在或无权限操作");
            }
            
            // 验证消息是否已经已读
            TpChatMsg message = messages.get(0);
            if (message.getIsRead() != null && message.getIsRead() == 1) {
                // 消息已经已读，返回0
                return 0;
            }
            
            // 标记为已读
            message.setIsRead(1);
            this.updateById(message);
            
            // 推送未读数量更新
            updateUnreadCount(userId);
            
            return 1;
        } else if (targetUserId != null) {
            // 3. 标记与某个用户的所有未读消息为已读
            // 验证对方用户是否存在
            TpUser targetUser = userService.getById(targetUserId);
            if (targetUser == null || targetUser.getIsDeleted() == 1) {
                throw new BusinessException(ResultCodeEnum.NOT_FOUND, "对方用户不存在");
            }
            
            // 不能标记自己发送给自己的消息（虽然这种情况很少见）
            if (targetUserId.equals(userId)) {
                throw new BusinessException(ResultCodeEnum.PARAM_ERROR, "不能标记与自己的消息为已读");
            }
            
            wrapper.eq(TpChatMsg::getSendUserId, targetUserId);
            wrapper.eq(TpChatMsg::getRecvUserId, userId);
            wrapper.eq(TpChatMsg::getIsRead, 0);
            
            List<TpChatMsg> messages = this.list(wrapper);
            if (messages.isEmpty()) {
                // 没有未读消息，返回0
                return 0;
            }
            
            // 批量标记为已读
            int count = messages.size();
            for (TpChatMsg msg : messages) {
                msg.setIsRead(1);
            }
            this.updateBatchById(messages);
            
            // 推送未读数量更新
            updateUnreadCount(userId);
            
            return count;
        }
        
        return 0;
    }

    /**
     * 更新并推送用户的未读消息数量
     * @param userId 用户ID
     */
    private void updateUnreadCount(Integer userId) {
        try {
            // 查询未读消息数量
            LambdaQueryWrapper<TpChatMsg> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(TpChatMsg::getRecvUserId, userId);
            wrapper.eq(TpChatMsg::getIsRead, 0);
            wrapper.eq(TpChatMsg::getIsDeleted, 0);
            long unreadCount = this.count(wrapper);
            
            // 推送未读数量更新
            ChatWebSocketServer.pushUnreadCount(userId, (int) unreadCount);
        } catch (Exception e) {
            log.error("更新未读消息数量失败：userId={}", userId, e);
        }
    }
}




