package com.smartmeeting.notice.websocket;

import com.smartmeeting.common.entity.NoticeEntity;
import jakarta.websocket.*;
import jakarta.websocket.server.PathParam;
import jakarta.websocket.server.ServerEndpoint;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 多终端WebSocket服务器
 * 支持PC端、手机端、平板端同时在线
 */
@Component
@ServerEndpoint("/ws/notice/{userId}")
public class MultiDeviceWebSocketServer {

    private static final Logger log = LoggerFactory.getLogger(MultiDeviceWebSocketServer.class);

    /** 在线用户连接池 <userId, Session> */
    private static final Map<Long, Session> ONLINE_SESSIONS = new ConcurrentHashMap<>();

    /**
     * 连接建立
     */
    @OnOpen
    public void onOpen(Session session, @PathParam("userId") Long userId) {
        ONLINE_SESSIONS.put(userId, session);
        log.info("WebSocket连接建立 - userId: {}, sessionId: {}", userId, session.getId());
    }

    /**
     * 连接关闭
     */
    @OnClose
    public void onClose(Session session, @PathParam("userId") Long userId) {
        ONLINE_SESSIONS.remove(userId, session);
        log.info("WebSocket连接关闭 - userId: {}", userId);
    }

    /**
     * 收到消息
     */
    @OnMessage
    public void onMessage(String message, Session session) {
        log.debug("WebSocket收到消息: {}", message);
    }

    /**
     * 发生错误
     */
    @OnError
    public void onError(Session session, Throwable error) {
        log.error("WebSocket错误: {}", error.getMessage());
    }

    /**
     * 向指定用户推送通知
     */
    public void sendNoticeToUser(Long userId, NoticeEntity notice) {
        Session session = ONLINE_SESSIONS.get(userId);
        if (session != null && session.isOpen()) {
            try {
                String message = String.format(
                        "{\"type\":\"%s\",\"title\":\"%s\",\"content\":\"%s\",\"id\":%d}",
                        notice.getNoticeType(), notice.getTitle(),
                        notice.getContent(), notice.getId()
                );
                session.getBasicRemote().sendText(message);
            } catch (IOException e) {
                log.error("WebSocket推送失败 - userId: {}, error: {}", userId, e.getMessage());
            }
        }
    }
}
