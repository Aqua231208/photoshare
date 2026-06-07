package cn.lingnan.photo.websocket;

import cn.lingnan.photo.util.JwtUtil;
import cn.lingnan.photo.vo.ChatMessageVO;
import cn.lingnan.photo.vo.WebSocketMessage;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import jakarta.websocket.*;
import jakarta.websocket.server.ServerEndpoint;
import java.io.IOException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArraySet;

@Slf4j
@Component
@ServerEndpoint("/ws/chat")
public class ChatWebSocketServer {

    private static final ConcurrentHashMap<Integer, CopyOnWriteArraySet<Session>> userSessions = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<String, Integer> sessionUsers = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<String, Boolean> sessionAuthed = new ConcurrentHashMap<>();

    private static JwtUtil jwtUtil;
    private static final ObjectMapper objectMapper = new ObjectMapper();

    private Session session;

    public static void setJwtUtil(JwtUtil jwtUtil) {
        ChatWebSocketServer.jwtUtil = jwtUtil;
    }

    @OnOpen
    public void onOpen(Session session) {
        this.session = session;
        sessionAuthed.put(session.getId(), false);
        log.debug("WebSocket连接已建立，等待认证: SessionId={}", session.getId());
    }

    @OnMessage
    public void onMessage(String message, Session session) {
        try {
            WebSocketMessage wsMessage = objectMapper.readValue(message, WebSocketMessage.class);

            // 处理认证消息（连接后第一条消息必须是AUTH）
            if (WebSocketMessage.MessageType.AUTH.equals(wsMessage.getType())) {
                handleAuth(session, wsMessage);
                return;
            }

            // 未认证的连接忽略其他消息
            if (!Boolean.TRUE.equals(sessionAuthed.get(session.getId()))) {
                session.close(new CloseReason(CloseReason.CloseCodes.VIOLATED_POLICY, "请先认证"));
                return;
            }

            Integer userId = sessionUsers.get(session.getId());

            // 处理心跳
            if (WebSocketMessage.MessageType.PING.equals(wsMessage.getType())) {
                sendMessage(session, new WebSocketMessage(WebSocketMessage.MessageType.PONG, "pong"));
            }
        } catch (Exception e) {
            log.error("处理WebSocket消息异常", e);
        }
    }

    private void handleAuth(Session session, WebSocketMessage wsMessage) {
        try {
            String token = wsMessage.getData() != null ? wsMessage.getData().toString() : null;
            if (token == null || token.isEmpty()) {
                session.close(new CloseReason(CloseReason.CloseCodes.CANNOT_ACCEPT, "Token不能为空"));
                return;
            }

            if (token.startsWith("Bearer ")) {
                token = token.substring(7);
            }

            if (!jwtUtil.validateToken(token)) {
                session.close(new CloseReason(CloseReason.CloseCodes.CANNOT_ACCEPT, "Token无效或已过期"));
                return;
            }

            Integer userId = jwtUtil.getUserIdFromToken(token);
            if (userId == null) {
                session.close(new CloseReason(CloseReason.CloseCodes.CANNOT_ACCEPT, "Token无效"));
                return;
            }

            sessionAuthed.put(session.getId(), true);
            userSessions.putIfAbsent(userId, new CopyOnWriteArraySet<>());
            userSessions.get(userId).add(session);
            sessionUsers.put(session.getId(), userId);

            log.info("WebSocket认证成功: userId={}, sessionId={}, 在线用户数={}", userId, session.getId(), userSessions.size());

            sendMessage(session, new WebSocketMessage(WebSocketMessage.MessageType.PONG, "认证成功"));

        } catch (IOException e) {
            log.error("WebSocket认证异常", e);
        }
    }

    @OnClose
    public void onClose(Session session) {
        Integer userId = sessionUsers.get(session.getId());
        if (userId != null) {
            cleanupSession(session, userId);
            log.info("WebSocket连接关闭: userId={}, sessionId={}, 在线用户数={}", userId, session.getId(), userSessions.size());
        }
        sessionAuthed.remove(session.getId());
    }

    private void cleanupSession(Session session, Integer userId) {
        sessionUsers.remove(session.getId());
        CopyOnWriteArraySet<Session> sessions = userSessions.get(userId);
        if (sessions != null) {
            sessions.remove(session);
            if (sessions.isEmpty()) {
                userSessions.remove(userId);
            }
        }
        try {
            if (session.isOpen()) {
                session.close();
            }
        } catch (Exception e) {
            log.debug("关闭WebSocket会话时发生异常: sessionId={}", session.getId());
        }
    }

    @OnError
    public void onError(Session session, Throwable error) {
        if (error instanceof IOException &&
            (error.getMessage() != null && error.getMessage().contains("ClosedChannelException"))) {
            log.debug("WebSocket连接已关闭: sessionId={}", session.getId());
        } else {
            log.error("WebSocket发生错误: sessionId={}", session.getId(), error);
        }
        Integer userId = sessionUsers.get(session.getId());
        if (userId != null) {
            cleanupSession(session, userId);
        }
        sessionAuthed.remove(session.getId());
    }

    private void sendMessage(Session session, WebSocketMessage message) {
        try {
            if (session != null && session.isOpen()) {
                String json = objectMapper.writeValueAsString(message);
                session.getBasicRemote().sendText(json);
            }
        } catch (IOException e) {
            if (e.getMessage() != null && e.getMessage().contains("ClosedChannelException")) {
                log.debug("发送消息失败，连接已关闭: sessionId={}", session.getId());
            } else {
                log.warn("发送WebSocket消息失败: sessionId={}", session.getId(), e.getMessage());
            }
        } catch (Exception e) {
            log.error("发送WebSocket消息失败: sessionId={}", session.getId(), e);
        }
    }

    public static void pushNewMessage(Integer userId, ChatMessageVO chatMessage) {
        CopyOnWriteArraySet<Session> sessions = userSessions.get(userId);
        if (sessions == null || sessions.isEmpty()) {
            return;
        }
        WebSocketMessage wsMessage = new WebSocketMessage(WebSocketMessage.MessageType.NEW_MESSAGE, chatMessage);
        for (Session session : sessions) {
            try {
                if (session != null && session.isOpen()) {
                    session.getBasicRemote().sendText(objectMapper.writeValueAsString(wsMessage));
                } else {
                    sessions.remove(session);
                }
            } catch (IOException e) {
                if (e.getMessage() != null && e.getMessage().contains("ClosedChannelException")) {
                    sessions.remove(session);
                } else {
                    log.warn("推送新消息失败: userId={}, sessionId={}", userId, session.getId(), e.getMessage());
                }
            } catch (Exception e) {
                log.error("推送新消息失败: userId={}, sessionId={}", userId, session.getId(), e);
            }
        }
        if (sessions.isEmpty()) {
            userSessions.remove(userId);
        }
    }

    public static void pushUnreadCount(Integer userId, Integer unreadCount) {
        CopyOnWriteArraySet<Session> sessions = userSessions.get(userId);
        if (sessions == null || sessions.isEmpty()) {
            return;
        }
        WebSocketMessage wsMessage = new WebSocketMessage(WebSocketMessage.MessageType.UNREAD_COUNT, unreadCount);
        for (Session session : sessions) {
            try {
                if (session != null && session.isOpen()) {
                    session.getBasicRemote().sendText(objectMapper.writeValueAsString(wsMessage));
                } else {
                    sessions.remove(session);
                }
            } catch (IOException e) {
                if (e.getMessage() != null && e.getMessage().contains("ClosedChannelException")) {
                    sessions.remove(session);
                } else {
                    log.warn("推送未读数量失败: userId={}", userId, session.getId(), e.getMessage());
                }
            } catch (Exception e) {
                log.error("推送未读数量失败: userId={}, sessionId={}", userId, session.getId(), e);
            }
        }
        if (sessions.isEmpty()) {
            userSessions.remove(userId);
        }
    }

    public static boolean isUserOnline(Integer userId) {
        CopyOnWriteArraySet<Session> sessions = userSessions.get(userId);
        return sessions != null && !sessions.isEmpty();
    }

    public static int getOnlineUserCount() {
        return userSessions.size();
    }
}
