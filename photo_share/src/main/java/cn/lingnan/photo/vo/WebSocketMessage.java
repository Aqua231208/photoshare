package cn.lingnan.photo.vo;

import lombok.Data;

import java.io.Serializable;

@Data
public class WebSocketMessage implements Serializable {
    private static final long serialVersionUID = 1L;

    private String type;
    private Object data;

    public WebSocketMessage() {
    }

    public WebSocketMessage(String type, Object data) {
        this.type = type;
        this.data = data;
    }

    public static class MessageType {
        public static final String AUTH = "AUTH";
        public static final String NEW_MESSAGE = "NEW_MESSAGE";
        public static final String UNREAD_COUNT = "UNREAD_COUNT";
        public static final String PING = "PING";
        public static final String PONG = "PONG";
    }
}
