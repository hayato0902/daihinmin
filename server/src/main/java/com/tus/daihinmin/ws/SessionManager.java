package com.tus.daihinmin.ws;

import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * セッション管理
 * resumeTokenによる再接続復元を担当
 */
@Component
public class SessionManager {
    
    // resumeToken -> PlayerSession
    private final Map<String, PlayerSession> activeSessions = new ConcurrentHashMap<>();
    
    /**
     * 新しいセッションを作成
     */
    public PlayerSession createSession(String playerId, String playerName) {
        String resumeToken = generateResumeToken();
        PlayerSession session = new PlayerSession(playerId, playerName, resumeToken);
        activeSessions.put(resumeToken, session);
        return session;
    }
    
    /**
     * resumeTokenでセッションを復帰
     */
    public PlayerSession resumeSession(String resumeToken) {
        return activeSessions.get(resumeToken);
    }
    
    /**
     * セッションを削除
     */
    public void removeSession(String resumeToken) {
        activeSessions.remove(resumeToken);
    }
    
    /**
     * resumeToken生成
     */
    private String generateResumeToken() {
        return "token_" + System.currentTimeMillis() + "_" + Math.random();
    }
    
    /**
     * プレイヤーセッション情報
     */
    public static class PlayerSession {
        private final String playerId;
        private final String playerName;
        private final String resumeToken;
        private String currentRoomId;
        private long lastHeartbeat;
        
        public PlayerSession(String playerId, String playerName, String resumeToken) {
            this.playerId = playerId;
            this.playerName = playerName;
            this.resumeToken = resumeToken;
            this.lastHeartbeat = System.currentTimeMillis();
        }
        
        // Getters and Setters
        public String getPlayerId() { return playerId; }
        public String getPlayerName() { return playerName; }
        public String getResumeToken() { return resumeToken; }
        public String getCurrentRoomId() { return currentRoomId; }
        public void setCurrentRoomId(String currentRoomId) { this.currentRoomId = currentRoomId; }
        public long getLastHeartbeat() { return lastHeartbeat; }
        public void updateHeartbeat() { this.lastHeartbeat = System.currentTimeMillis(); }
    }
}