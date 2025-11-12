package com.tus.daihinmin.ws.support;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tus.daihinmin.dto.GameStateBuilder;
import com.tus.daihinmin.dto.GameStateMessage;
import com.tus.daihinmin.dto.MessageDto;
import com.tus.daihinmin.engine.AutoPlayAgent;
import com.tus.daihinmin.engine.GameEngine;
import com.tus.daihinmin.engine.RoomManager;

/**
 * WebSocketメッセージの送受信ロジックを担うサービス。
 */
@Service
public class GameMessagingService {

    private static final Logger logger = LoggerFactory.getLogger(GameMessagingService.class);

    private final ObjectMapper objectMapper;
    private final PlayerConnectionRegistry connectionRegistry;
    private final RoomManager roomManager;
    private final AutoPlayAgent autoPlayAgent;

    public GameMessagingService(
            ObjectMapper objectMapper,
            PlayerConnectionRegistry connectionRegistry,
            RoomManager roomManager,
            AutoPlayAgent autoPlayAgent) {
        this.objectMapper = objectMapper;
        this.connectionRegistry = connectionRegistry;
        this.roomManager = roomManager;
        this.autoPlayAgent = autoPlayAgent;
    }

    public void sendJson(WebSocketSession session, Object payload) throws IOException {
        if (session == null || !session.isOpen()) {
            return;
        }
        String json = objectMapper.writeValueAsString(payload);
        session.sendMessage(new TextMessage(json));
        logger.debug("Sent JSON message to {}: {}", session.getId(), payload.getClass().getSimpleName());
    }

    public void sendError(WebSocketSession session, String code, String message) throws IOException {
        sendJson(session, new MessageDto.ErrorMessage(code, message));
    }

    public void broadcastJsonToRoom(String roomId, Object payload, String excludePlayerId) throws IOException {
        RoomManager.GameRoom room = roomManager.getRoom(roomId);
        if (room == null) {
            return;
        }
        for (RoomManager.Player player : room.getPlayers().values()) {
            if (excludePlayerId != null && excludePlayerId.equals(player.getPlayerId())) {
                continue;
            }
            WebSocketSession targetSession = connectionRegistry.getSessionByPlayerId(player.getPlayerId());
            sendJson(targetSession, payload);
        }
    }

    public void broadcastGameState(String roomId, GameEngine.GameContext gameContext, GameEngine.GameResult result) throws IOException {
        RoomManager.GameRoom room = roomManager.getRoom(roomId);
        if (room == null) {
            logger.warn("Room not found: {}", roomId);
            return;
        }

        Map<String, String> playerNames = new HashMap<>();
        Map<String, Boolean> cpuPlayers = new HashMap<>();
        for (RoomManager.Player player : room.getPlayers().values()) {
            playerNames.put(player.getPlayerId(), player.getPlayerName());
            cpuPlayers.put(player.getPlayerId(), autoPlayAgent.isAutoPlay(player.getPlayerId()));
        }

        for (RoomManager.Player player : room.getPlayers().values()) {
            WebSocketSession session = connectionRegistry.getSessionByPlayerId(player.getPlayerId());
            if (session == null || !session.isOpen()) {
                continue;
            }
            try {
                GameStateMessage gameState = GameStateBuilder
                        .create(gameContext, player.getPlayerId(), playerNames, cpuPlayers)
                        .withResult(result)
                        .build();
                sendJson(session, gameState);
            } catch (Exception e) {
                logger.error("Failed to send game state to player {}", player.getPlayerId(), e);
            }
        }
    }
}
