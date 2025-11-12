package com.tus.daihinmin.ws.support;

import java.util.Collections;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketSession;

/**
 * WebSocketセッションとプレイヤーIDの対応を管理するレジストリ。
 */
@Component
public class PlayerConnectionRegistry {

    private final Map<String, WebSocketSession> sessionsById = new ConcurrentHashMap<>();
    private final Map<String, String> playerToSession = new ConcurrentHashMap<>();
    private final Map<String, String> sessionToPlayer = new ConcurrentHashMap<>();

    public void registerSession(WebSocketSession session) {
        sessionsById.put(session.getId(), session);
    }

    /**
     * セッションを削除し、紐付いているプレイヤーIDがあれば返す。
     */
    public String removeSession(String sessionId) {
        sessionsById.remove(sessionId);
        String playerId = sessionToPlayer.remove(sessionId);
        if (playerId != null) {
            playerToSession.remove(playerId);
        }
        return playerId;
    }

    /**
     * プレイヤーとセッションを紐づける。
     */
    public void associatePlayer(String playerId, WebSocketSession session) {
        registerSession(session);
        String previousSessionId = playerToSession.put(playerId, session.getId());
        if (previousSessionId != null && !previousSessionId.equals(session.getId())) {
            sessionToPlayer.remove(previousSessionId);
        }
        sessionToPlayer.put(session.getId(), playerId);
    }

    public void dissociatePlayer(String playerId) {
        String sessionId = playerToSession.remove(playerId);
        if (sessionId != null) {
            sessionToPlayer.remove(sessionId);
        }
    }

    public WebSocketSession getSessionById(String sessionId) {
        return sessionsById.get(sessionId);
    }

    public WebSocketSession getSessionByPlayerId(String playerId) {
        String sessionId = playerToSession.get(playerId);
        return sessionId != null ? sessionsById.get(sessionId) : null;
    }

    public String findPlayerIdBySession(String sessionId) {
        return sessionToPlayer.get(sessionId);
    }

    public Map<String, WebSocketSession> getAllSessions() {
        return Collections.unmodifiableMap(sessionsById);
    }

    public Map<String, String> getPlayerSessionMap() {
        return Collections.unmodifiableMap(playerToSession);
    }
}
