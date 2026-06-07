package cn.lingnan.photo.config;

import cn.lingnan.photo.util.JwtUtil;
import cn.lingnan.photo.websocket.ChatWebSocketServer;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.server.standard.ServerEndpointExporter;

/**
 * WebSocket配置类
 * Spring Boot 3.x使用Jakarta EE，WebSocket配置更简单
 */
@Configuration
public class WebSocketConfig {

    @Autowired
    private JwtUtil jwtUtil;

    /**
     * 注册ServerEndpointExporter，用于扫描@ServerEndpoint注解
     * 这是Spring Boot 3.x中启用WebSocket的标准方式
     */
    @Bean
    public ServerEndpointExporter serverEndpointExporter() {
        return new ServerEndpointExporter();
    }

    /**
     * 注入JwtUtil到WebSocketServer
     * 由于@ServerEndpoint不是Spring管理的Bean，需要通过这种方式注入
     * 使用@PostConstruct确保在Bean初始化后执行
     */
    @PostConstruct
    public void configureWebSocketEndpoint() {
        ChatWebSocketServer.setJwtUtil(jwtUtil);
    }
}
