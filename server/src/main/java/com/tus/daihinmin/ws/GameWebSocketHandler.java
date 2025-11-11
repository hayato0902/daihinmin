package com.tus.daihinmin.ws;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tus.daihinmin.dto.GameStateBuilder;
import com.tus.daihinmin.dto.GameStateMessage;
import com.tus.daihinmin.dto.MessageDto;
import com.tus.daihinmin.engine.AutoPlayAgent;
import com.tus.daihinmin.engine.GameEngine;
import com.tus.daihinmin.rules.GameRule;
import com.tus.daihinmin.rules.model.RuleSet;
import com.tus.daihinmin.service.RuleService;
import com.tus.daihinmin.engine.RoomManager;
import com.tus.daihinmin.engine.RoomManager.PlayerType;

/**
 * WebSocketメッセージハンドラ
 * PRDで指定された平文プロトコル（KEY=VALUE形式）を処理
 */
@Component
public class GameWebSocketHandler extends TextWebSocketHandler {

    private static final Logger logger = LoggerFactory.getLogger(GameWebSocketHandler.class);
    
    private final SessionManager sessionManager;
    private final RoomManager roomManager;
    private final GameEngine gameEngine;
    private final AutoPlayAgent autoPlayAgent;
    private final RuleService ruleService;
    private final ObjectMapper objectMapper;
    
    // セッション管理（sessionId -> WebSocketSession）
    private final Map<String, WebSocketSession> sessions = new ConcurrentHashMap<>();
    
    // プレイヤー管理（playerId -> sessionId）
    private final Map<String, String> playerSessions = new ConcurrentHashMap<>();
    
    // ゲーム状態管理（roomId -> GameContext）
    private final Map<String, GameEngine.GameContext> gameStates = new ConcurrentHashMap<>();

    public GameWebSocketHandler(SessionManager sessionManager, RoomManager roomManager, GameEngine gameEngine, AutoPlayAgent autoPlayAgent, RuleService ruleService, ObjectMapper objectMapper) {
        this.sessionManager = sessionManager;
        this.roomManager = roomManager;
        this.gameEngine = gameEngine;
        this.autoPlayAgent = autoPlayAgent;
        this.ruleService = ruleService;
        this.objectMapper = objectMapper;
        
        // AutoPlayAgentの設定
        this.autoPlayAgent.setGameEngine(gameEngine);
        this.autoPlayAgent.setRoomManager(roomManager);
        this.autoPlayAgent.setCallback(new AutoPlayAgent.AutoPlayCallback() {
            @Override
            public void onAutoPlay(String playerId, String move, String roomId) {
                handleAutoPlay(playerId, move, roomId);
            }
            
            @Override
            public void onAutoPass(String playerId, String roomId) {
                handleAutoPass(playerId, roomId);
            }
        });
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        logger.info("WebSocket connection established: {}", session.getId());
        sessions.put(session.getId(), session);
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        String payload = message.getPayload();
        logger.debug("Received message from {}: {}", session.getId(), payload);
        
        try {
            Map<String, String> params;
            
            // JSON形式かテキスト形式かを判定
            if (payload.trim().startsWith("{")) {
                // JSON形式のメッセージをパース
                params = parseJsonMessage(payload);
            } else {
                // 後方互換性のためテキスト形式もサポート
                params = parseMessage(payload);
            }
            
            String type = params.get("type");
            
            if (type == null) {
                sendError(session, "MISSING_TYPE", "Message type is required");
                return;
            }
            
            // メッセージタイプで分岐
            switch (type) {
                case "HELLO" -> handleHello(session, params);
                case "CREATE_ROOM" -> handleCreateRoom(session, params);
                case "JOIN" -> handleJoin(session, params);
                case "JOIN_OR_CREATE" -> handleJoinOrCreate(session, params);
                case "START" -> handleStart(session, params);
                case "PLAY" -> handlePlay(session, params);
                case "PASS" -> handlePass(session, params);
                case "AUTO_PLAY", "AUTO_PLAY_TOGGLE" -> handleAutoPlayToggle(session, params);
                case "UPDATE_RULESET" -> handleUpdateRuleSet(session, params);
                case "HEARTBEAT" -> handleHeartbeat(session, params);
                default -> sendError(session, "UNKNOWN_TYPE", "Unknown message type: " + type);
            }
            
        } catch (Exception e) {
            logger.error("Error handling message from {}: {}", session.getId(), e.getMessage(), e);
            sendError(session, "PARSE_ERROR", "Failed to parse message");
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) throws Exception {
        logger.info("WebSocket connection closed: {} ({})", session.getId(), status);
        sessions.remove(session.getId());
        
        // WebSocketセッションは削除するが、SessionManagerのPlayerSessionは保持する
        // これにより、resumeTokenでの復帰が可能になる
        String playerId = findPlayerIdBySession(session.getId());
        if (playerId != null && !playerId.equals("unknown")) {
            playerSessions.remove(playerId);
            
            // プレイヤーが参加している部屋を検索
            RoomManager.GameRoom room = roomManager.findRoomByPlayer(playerId);
            if (room != null) {
                // ゲーム開始前なら部屋から削除、開始後なら残す
                if (room.getState() == RoomManager.GameState.WAITING) {
                    roomManager.removePlayerFromRoom(room.getRoomId(), playerId);
                    logger.info("Player {} removed from room {} (game not started)", playerId, room.getRoomId());
                    
                    // 他のプレイヤーに退室を通知
                    try {
                        broadcastToRoom(room.getRoomId(), 
                                String.format("type=PLAYER_LEFT playerId=%s", playerId), playerId);
                    } catch (IOException e) {
                        logger.error("Failed to broadcast player left message", e);
                    }
                } else {
                    logger.info("Player {} disconnected but remains in room {} (game in progress)", 
                            playerId, room.getRoomId());
                }
            }
            
            logger.info("Player {} disconnected but session preserved for resume", playerId);
        }
    }

    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) throws Exception {
        logger.error("WebSocket transport error for {}: {}", session.getId(), exception.getMessage(), exception);
    }

    /**
     * メッセージをパース（KEY=VALUE形式）- 後方互換性のため保持
     */
    private Map<String, String> parseMessage(String message) {
        Map<String, String> params = new HashMap<>();
        String[] parts = message.trim().split("\\s+");
        
        for (String part : parts) {
            int equalIndex = part.indexOf('=');
            if (equalIndex > 0) {
                String key = part.substring(0, equalIndex);
                String value = part.substring(equalIndex + 1);
                params.put(key, value);
            }
        }
        
        return params;
    }
    
    /**
     * JSON形式のメッセージをパース
     */
    private Map<String, String> parseJsonMessage(String json) {
        Map<String, String> params = new HashMap<>();
        
        try {
            // ObjectMapperでJSONをパース
            Map<String, Object> jsonMap = objectMapper.readValue(json, Map.class);
            
            // すべての値を文字列に変換
            for (Map.Entry<String, Object> entry : jsonMap.entrySet()) {
                if (entry.getValue() != null) {
                    params.put(entry.getKey(), entry.getValue().toString());
                }
            }
            
            logger.debug("Parsed JSON message: {}", params);
        } catch (Exception e) {
            logger.error("Failed to parse JSON message: {}", e.getMessage());
        }
        
        return params;
    }

    /**
     * HELLOメッセージ処理
     */
    private void handleHello(WebSocketSession session, Map<String, String> params) throws IOException {
        String name = params.get("name");
        String resumeToken = params.get("resumeToken");
        
        SessionManager.PlayerSession playerSession = null;
        String playerId;
        String responseResumeToken;
        
        // resumeTokenがある場合は復帰を試行
        if (resumeToken != null && !resumeToken.isEmpty() && !resumeToken.equals("null")) {
            playerSession = sessionManager.resumeSession(resumeToken);
            if (playerSession != null) {
                // 既存セッションを復帰
                playerId = playerSession.getPlayerId();
                responseResumeToken = playerSession.getResumeToken();
                logger.info("Player {} ({}) resumed with token {}", playerId, name, resumeToken);
            } else {
                // resumeTokenが無効な場合は新規作成
                playerSession = sessionManager.createSession("p" + System.currentTimeMillis(), name);
                playerId = playerSession.getPlayerId();
                responseResumeToken = playerSession.getResumeToken();
                logger.info("Invalid resume token {}, created new player {} ({})", resumeToken, playerId, name);
            }
        } else {
            // 新規セッション作成
            playerSession = sessionManager.createSession("p" + System.currentTimeMillis(), name);
            playerId = playerSession.getPlayerId();
            responseResumeToken = playerSession.getResumeToken();
            logger.info("New player {} ({}) connected", playerId, name);
        }
        
        // WebSocketセッション管理に追加
        playerSessions.put(playerId, session.getId());
        
        // WELCOME応答（JSON形式）
        MessageDto.WelcomeMessage welcome = new MessageDto.WelcomeMessage(
            playerId, 
            responseResumeToken, 
            "Welcome to Daihinmin!"
        );
        sendJsonMessage(session, welcome);
    }

    /**
     * CREATE_ROOMメッセージ処理
     */
    private void handleCreateRoom(WebSocketSession session, Map<String, String> params) throws IOException {
        String playerId = findPlayerIdBySession(session.getId());
        if (playerId == null || playerId.equals("unknown")) {
            sendError(session, "NOT_AUTHENTICATED", "Player not authenticated");
            return;
        }
        
        // 既に別の部屋に参加していないかチェック
        RoomManager.GameRoom currentRoom = roomManager.findRoomByPlayer(playerId);
        if (currentRoom != null) {
            sendError(session, "ALREADY_IN_ROOM", 
                    String.format("Already in room %s", currentRoom.getRoomId()));
            return;
        }
        
        // RoomManagerで部屋作成
        int seats = Integer.parseInt(params.getOrDefault("seats", "4"));
        
        if (!params.containsKey("roomId")) {
            sendError(session, "NO_ROOM_ID", "Room ID cannot be blank");
            return;
        }

        String roomId = params.getOrDefault("roomId", "defaultId");
        
        RoomManager.GameRoom room;
        
        // ruleSetIdが指定されている場合は新しいルールシステムを使用
        if (params.containsKey("ruleSetId")) {
            String ruleSetId = params.get("ruleSetId");
            RuleSet ruleSet = ruleService.getRuleSet(ruleSetId);
            
            if (ruleSet == null) {
                // ルールセットが見つからない場合はデフォルトを使用
                logger.warn("Rule set not found: {}, using default", ruleSetId);
                ruleSet = ruleService.getDefaultRuleSet();
            }
            
            room = roomManager.createRoomWithIdAndRuleSet(roomId, seats, ruleSet);
            logger.info("Room created with RuleSet: {}", ruleSet.getName());
        } else {
            // 旧システム（後方互換性のため）
            GameRule rule = new GameRule();
            rule.setEnableEightCut(Boolean.parseBoolean(params.getOrDefault("enableEightCut", "true")));
            rule.setEnableRevolution(Boolean.parseBoolean(params.getOrDefault("enableRevolution", "false")));
            rule.setEnableJBack(Boolean.parseBoolean(params.getOrDefault("enableJBack", "false")));
            rule.setEnableSequence(Boolean.parseBoolean(params.getOrDefault("enableSequence", "false")));
            
            room = roomManager.createRoomWithId(roomId, seats, rule);
            logger.info("Room created with GameRule (legacy mode)");
        }

        // 作成者を自動的に参加させる
        String playerName = params.getOrDefault("name", "Player");
        
        boolean joined = roomManager.joinRoom(roomId, playerId, playerName, PlayerType.HOST);
        if (joined) {
            // ROOM_CREATEDメッセージ送信（JSON形式）
            MessageDto.RoomCreatedMessage roomCreated = new MessageDto.RoomCreatedMessage(
                roomId, 
                "Room created successfully"
            );
            // ルールセット情報を追加
            if (room.getRuleSetId() != null) {
                roomCreated.setRuleSetId(room.getRuleSetId());
                roomCreated.setRuleSetName(room.getRuleSetName());
            }
            sendJsonMessage(session, roomCreated);
            
            // JOINEDメッセージ送信（JSON形式）
            MessageDto.JoinedMessage joinedMsg = new MessageDto.JoinedMessage(roomId, "Joined room successfully");
            for (RoomManager.Player p : room.getPlayers().values()) {
                MessageDto.JoinedMessage.PlayerInfo playerInfo = new MessageDto.JoinedMessage.PlayerInfo(
                    p.getPlayerId(), p.getPlayerName(), p.getSeat()
                );
                joinedMsg.getPlayers().add(playerInfo);
            }
            // ルールセット情報を追加
            if (room.getRuleSetId() != null) {
                joinedMsg.setRuleSetId(room.getRuleSetId());
                joinedMsg.setRuleSetName(room.getRuleSetName());
            }
            sendJsonMessage(session, joinedMsg);
            logger.info("Room {} created by player {}", roomId, playerId);
        } else {
            sendMessage(session, "function called3");
            sendError(session, "ROOM_FULL", "Could not join created room");
        }
    }

    /**
     * JOINメッセージ処理
     */
    private void handleJoin(WebSocketSession session, Map<String, String> params) throws IOException {
        String roomId = params.get("roomId");
        String playerId = findPlayerIdBySession(session.getId());
        
        if (playerId == null || playerId.equals("unknown")) {
            sendError(session, "NOT_AUTHENTICATED", "Player not authenticated");
            return;
        }
        
        if (roomId == null || roomId.trim().isEmpty()) {
            sendError(session, "MISSING_ROOM_ID", "Room ID is required");
            return;
        }

        // 既に別の部屋に参加していないかチェック
        RoomManager.GameRoom currentRoom = roomManager.findRoomByPlayer(playerId);
        if (currentRoom != null) {
            sendError(session, "ALREADY_IN_ROOM", 
                    String.format("Already in room %s", currentRoom.getRoomId()));
            return;
        }

        // RoomManagerで参加処理  
        String playerName = params.getOrDefault("name", "Player");
        
        boolean joined = roomManager.joinRoom(roomId, playerId, playerName, PlayerType.GUEST);
        if (joined) {
            RoomManager.GameRoom room = roomManager.getRoom(roomId);
            if (room != null) {
                // JOINEDメッセージ送信（JSON形式）
                MessageDto.JoinedMessage joinedMsg = new MessageDto.JoinedMessage(roomId, "Joined room successfully");
                
                // 全プレイヤー情報を追加
                for (RoomManager.Player p : room.getPlayers().values()) {
                    MessageDto.JoinedMessage.PlayerInfo playerInfo = new MessageDto.JoinedMessage.PlayerInfo(
                        p.getPlayerId(), p.getPlayerName(), p.getSeat()
                    );
                    joinedMsg.getPlayers().add(playerInfo);
                }
                
                // ルールセット情報を追加
                if (room.getRuleSetId() != null) {
                    joinedMsg.setRuleSetId(room.getRuleSetId());
                    joinedMsg.setRuleSetName(room.getRuleSetName());
                }
                
                sendJsonMessage(session, joinedMsg);
                
                // 部屋の他のプレイヤーにも通知（JSON形式）
                RoomManager.Player joinedPlayer = room.getPlayers().values().stream()
                    .filter(p -> p.getPlayerId().equals(playerId))
                    .findFirst()
                    .orElse(null);
                
                if (joinedPlayer != null) {
                    MessageDto.JoinedMessage.PlayerInfo newPlayerInfo = new MessageDto.JoinedMessage.PlayerInfo(
                        playerId, playerName, joinedPlayer.getSeat()
                    );
                    MessageDto.JoinedMessage playerJoinedMsg = new MessageDto.JoinedMessage(roomId, playerName + " joined the room");
                    playerJoinedMsg.getPlayers().add(newPlayerInfo);
                    
                    broadcastJsonToRoom(roomId, playerJoinedMsg, playerId);
                    
                    logger.info("Player {} joined room {} (seat {})", playerId, roomId, joinedPlayer.getSeat());
                }
            }
        } else {
            RoomManager.GameRoom room = roomManager.getRoom(roomId);
            if (room == null) {
                sendError(session, "ROOM_NOT_FOUND", "Room does not exist");
            } else if (room.isFull()) {
                sendError(session, "ROOM_FULL", "Room is full");
            } else {
                sendError(session, "JOIN_FAILED", "Could not join room");
            }
        }
    }

    /**
     * STARTメッセージ処理
     */
    private void handleStart(WebSocketSession session, Map<String, String> params) throws IOException {
        String roomId = params.get("roomId");
        String playerId = findPlayerIdBySession(session.getId());
        
        if (playerId == null || playerId.equals("unknown")) {
            sendError(session, "NOT_AUTHENTICATED", "Player not authenticated");
            return;
        }
        
        RoomManager.GameRoom room = roomManager.getRoom(roomId);
        if (room == null) {
            sendError(session, "ROOM_NOT_FOUND", "Room does not exist");
            return;
        }
        
        if (!room.hasPlayer(playerId)) {
            sendError(session, "NOT_IN_ROOM", "You are not in this room");
            return;
        }
        
        if (room.getState() != RoomManager.GameState.WAITING) {
            sendError(session, "GAME_ALREADY_STARTED", "Game is not in waiting state");
            return;
        }
        
        if (!room.isFull()) {
            sendError(session, "ROOM_NOT_FULL", "Room is not full yet");
            return;
        }
        
        // // プレイヤーの開始リクエストを追加
        // room.addStartRequest(playerId);
        
        // // 全員が開始をリクエストしたかチェック
        // if (room.allPlayersRequestedStart()) {
        //     // ゲーム開始
        //     startGame(room);
        // } else {
        //     // 他のプレイヤーに開始リクエストを通知
        //     int requestedCount = room.getStartRequests().size();
        //     int totalPlayers = room.getPlayers().size();
            
        //     broadcastToRoom(roomId, String.format("type=START_REQUESTED playerId=%s count=%d total=%d", 
        //             playerId, requestedCount, totalPlayers), null);
            
        //     sendMessage(session, String.format("type=START_ACKNOWLEDGED count=%d total=%d", 
        //             requestedCount, totalPlayers));
        // }
        
        if (room.isHost(playerId)) {
          startGame(room);
        } else {
          sendError(session, "PLAYER_NOT_HOST", "Player is not the room host");
        }
    }
    
    /**
     * 実際のゲーム開始処理
     */
    private void startGame(RoomManager.GameRoom room) throws IOException {
        String roomId = room.getRoomId();
        int seats = room.getMaxSeats();
        
        // 部屋の状態をPLAYINGに変更
        room.setState(RoomManager.GameState.PLAYING);
        room.clearStartRequests();
        
        // プレイヤーIDリストを作成
        List<String> playerIds = room.getPlayers().values().stream()
                .map(RoomManager.Player::getPlayerId)
                .collect(java.util.stream.Collectors.toList());
        
        // ゲーム状態を初期化
        // RuleSetまたはGameRuleを取得（RuleSetを優先）
        RuleSet ruleSet = room.getRuleSet();
        GameRule rule = room.getRule();
        
        // RuleSetもGameRuleもnullの場合はデフォルトを使用
        if (ruleSet == null && rule == null) {
            logger.warn("No rule set or game rule found for room {}, using default rule set", roomId);
            ruleSet = ruleService.getDefaultRuleSet();
        }
        
        // RuleSetが設定されている場合はGameRuleを使用しない（nullを渡す）
        GameRule ruleToPass = (ruleSet != null) ? null : rule;
        GameEngine.GameContext gameContext = gameEngine.initializeGame(roomId, seats, playerIds, ruleToPass);
        
        // RuleSetが設定されている場合はGameContextに設定
        if (ruleSet != null) {
            gameContext.setRuleSet(ruleSet);
            logger.info("RuleSet applied to game context: {}", ruleSet.getName());
        } else if (rule != null) {
            gameContext.setRule(rule);
            logger.info("GameRule applied to game context");
        }
        
        gameStates.put(roomId, gameContext);
        
        // 現在のプレイヤー名を取得
        RoomManager.Player currentPlayer = room.getPlayers().values().stream()
                .filter(p -> p.getPlayerId().equals(gameContext.getCurrentPlayerId()))
                .findFirst()
                .orElse(null);
        String currentPlayerName = currentPlayer != null ? currentPlayer.getPlayerName() : gameContext.getCurrentPlayerId();
        
        // 全プレイヤーに手札を配布（JSON形式）
        for (Map.Entry<String, List<com.tus.daihinmin.engine.Card>> entry : gameContext.getPlayerHands().entrySet()) {
            String playerId = entry.getKey();
            List<com.tus.daihinmin.engine.Card> hand = entry.getValue();
            
            String sessionId = playerSessions.get(playerId);
            if (sessionId != null) {
                WebSocketSession playerSession = sessions.get(sessionId);
                if (playerSession != null && playerSession.isOpen()) {
                    // GAME_STARTEDメッセージを構築
                    MessageDto.GameStartedMessage gameStarted = new MessageDto.GameStartedMessage();
                    gameStarted.setMessage("Game started!");
                    
                    // RuleSetまたはGameRuleを設定（RuleSetを優先）
                    if (ruleSet != null) {
                        gameStarted.setRuleSet(ruleSet);
                        logger.debug("Sending RuleSet to player {}: {}", playerId, ruleSet.getName());
                    } else if (rule != null) {
                        gameStarted.setRule(rule);
                        logger.debug("Sending GameRule to player {}", playerId);
                    }
                    
                    // 自分の手札を追加
                    List<String> myHand = hand.stream()
                            .map(com.tus.daihinmin.engine.Card::toString)
                            .collect(java.util.stream.Collectors.toList());
                    gameStarted.setMyHand(myHand);
                    
                    // 現在のプレイヤー情報
                    gameStarted.setCurrentPlayerId(gameContext.getCurrentPlayerId());
                    gameStarted.setCurrentPlayerName(currentPlayerName);
                    
                    // 全プレイヤー情報を追加
                    for (RoomManager.Player player : room.getPlayers().values()) {
                        List<com.tus.daihinmin.engine.Card> playerHand = gameContext.getPlayerHands().get(player.getPlayerId());
                        int cardCount = playerHand != null ? playerHand.size() : 0;
                        
                        MessageDto.GameStartedMessage.PlayerInfo playerInfo = new MessageDto.GameStartedMessage.PlayerInfo(
                            player.getPlayerId(),
                            player.getPlayerName(),
                            player.getSeat(),
                            cardCount
                        );
                        gameStarted.getPlayers().add(playerInfo);
                    }
                    
                    sendJsonMessage(playerSession, gameStarted);
                }
            }
        }
        
        // 最初のプレイヤーが自動プレイかチェック
        autoPlayAgent.checkAndScheduleAutoPlay(roomId, gameContext.getCurrentPlayerId(), gameContext);
        
        logger.info("Game started in room {} with players: {}", roomId, playerIds);
    }

    /**
     * PLAYメッセージ処理
     */
    private void handlePlay(WebSocketSession session, Map<String, String> params) throws IOException {
        String roomId = params.get("roomId");
        String move = params.get("move");
        String playerId = findPlayerIdBySession(session.getId());
        
        if (playerId == null || playerId.equals("unknown")) {
            sendError(session, "NOT_AUTHENTICATED", "Player not authenticated");
            return;
        }
        
        if (roomId == null || move == null) {
            sendError(session, "MISSING_PARAMS", "Room ID and move are required");
            return;
        }
        
        GameEngine.GameContext gameContext = gameStates.get(roomId);
        if (gameContext == null) {
            sendError(session, "GAME_NOT_STARTED", "Game has not started");
            return;
        }
        
        // GameEngineで手の合法性チェックと適用
        GameEngine.GameResult result = gameEngine.applyMove(playerId, move, gameContext);
        
        if (result.isSuccess()) {
            // JSON形式でゲーム状態を全プレイヤーに送信
            broadcastGameState(roomId, gameContext, result);
            
            // ログ出力
            RoomManager.GameRoom room = roomManager.getRoom(roomId);
            String playerName = playerId;
            if (room != null) {
                RoomManager.Player player = room.getPlayers().values().stream()
                        .filter(p -> p.getPlayerId().equals(playerId))
                        .findFirst()
                        .orElse(null);
                if (player != null) {
                    playerName = player.getPlayerName();
                }
            }
            
            logger.info("Player {} ({}) played {} in room {}", playerId, playerName, move, roomId);
            
            if (result.isJBackTriggered()) {
                logger.info("Jバック効果が発動");
            }
            if (result.isEightCutTriggered()) {
                logger.info("8切り効果が発動");
            }
            if (result.isSkipTriggered()) {
                logger.info("スキップ効果が発動: {} 人スキップ", result.getSkipCount());
            }
            if (result.isRevolutionTriggered()) {
                logger.info("革命効果が発動");
            }
            if (result.isPlayerFinished()) {
                logger.info("プレイヤー {} が {}位で終了", playerName, result.getPlayerRank());
            }
            if (result.isGameFinished()) {
                logger.info("ゲーム終了");
            }
            
            // 次のプレイヤーも自動プレイかチェック
            autoPlayAgent.checkAndScheduleAutoPlay(roomId, gameContext.getCurrentPlayerId(), gameContext);
        } else {
            sendError(session, "INVALID_MOVE", result.getMessage());
            logger.info("Invalid move by player {} in room {}: {}", playerId, roomId, result.getMessage());
        }
    }

    /**
     * PASSメッセージ処理
     */
    private void handlePass(WebSocketSession session, Map<String, String> params) throws IOException {
        String roomId = params.get("roomId");
        String playerId = findPlayerIdBySession(session.getId());
        
        if (playerId == null || playerId.equals("unknown")) {
            sendError(session, "NOT_AUTHENTICATED", "Player not authenticated");
            return;
        }
        
        if (roomId == null) {
            sendError(session, "MISSING_PARAMS", "Room ID is required");
            return;
        }
        
        GameEngine.GameContext gameContext = gameStates.get(roomId);
        if (gameContext == null) {
            sendError(session, "GAME_NOT_STARTED", "Game has not started");
            return;
        }
        
        // GameEngineでパス処理
        GameEngine.GameResult result = gameEngine.processPass(playerId, gameContext);
        
        if (result.isSuccess()) {
            // JSON形式でゲーム状態を全プレイヤーに送信
            broadcastGameState(roomId, gameContext, result);
            
            // ログ出力
            RoomManager.GameRoom room = roomManager.getRoom(roomId);
            String playerName = playerId;
            if (room != null) {
                RoomManager.Player player = room.getPlayers().values().stream()
                        .filter(p -> p.getPlayerId().equals(playerId))
                        .findFirst()
                        .orElse(null);
                if (player != null) {
                    playerName = player.getPlayerName();
                }
            }
            
            logger.info("Player {} ({}) passed in room {}", playerId, playerName, roomId);
            
            if (result.getMessage() != null && result.getMessage().contains("全員パス")) {
                logger.info("全員パスで場がクリアされました");
            }
            
            if (result.isGameFinished()) {
                logger.info("ゲーム終了");
            }
            
            // 次のプレイヤーも自動プレイかチェック
            autoPlayAgent.checkAndScheduleAutoPlay(roomId, gameContext.getCurrentPlayerId(), gameContext);
        } else {
            sendError(session, "INVALID_PASS", result.getMessage());
            logger.info("Invalid pass by player {} in room {}: {}", playerId, roomId, result.getMessage());
        }
    }

    /**
     * JOIN_OR_CREATEメッセージ処理
     * 部屋IDが存在すれば参加、存在しなければ作成
     */
    private void handleJoinOrCreate(WebSocketSession session, Map<String, String> params) throws IOException {
        String roomId = params.get("roomId");
        String playerId = findPlayerIdBySession(session.getId());
        
        if (playerId == null || playerId.equals("unknown")) {
            sendError(session, "NOT_AUTHENTICATED", "Player not authenticated");
            return;
        }
        
        if (roomId == null || roomId.trim().isEmpty()) {
            sendError(session, "MISSING_ROOM_ID", "Room ID is required");
            return;
        }

        // 既に別の部屋に参加していないかチェック
        RoomManager.GameRoom currentRoom = roomManager.findRoomByPlayer(playerId);
        if (currentRoom != null) {
            sendError(session, "ALREADY_IN_ROOM", 
                    String.format("Already in room %s", currentRoom.getRoomId()));
            return;
        }

        String playerName = params.getOrDefault("name", "Player");
        
        // 部屋の存在確認
        RoomManager.GameRoom existingRoom = roomManager.getRoom(roomId);
        
        if (existingRoom != null) {
            // 既に同じ部屋にいる場合の確認
            if (existingRoom.hasPlayer(playerId)) {
                sendError(session, "ALREADY_IN_ROOM", 
                        String.format("Already in room %s", roomId));
                return;
            }
            
            // 部屋が存在する場合は参加処理
            boolean joined = roomManager.joinRoom(roomId, playerId, playerName, PlayerType.GUEST);
            if (joined) {
                RoomManager.GameRoom room = roomManager.getRoom(roomId);
                if (room != null) {
                    int seat = room.getPlayers().size();
                    sendMessage(session, String.format("type=JOINED roomId=%s playerId=%s seat=%d playerName=%s", 
                            roomId, playerId, seat, playerName));
                    
                    // 新規参加者に既存プレイヤー情報を送信
                    for (RoomManager.Player player : room.getPlayers().values()) {
                        if (!player.getPlayerId().equals(playerId)) {
                            sendMessage(session, String.format("type=PLAYER_JOINED playerId=%s seat=%d playerName=%s", 
                                    player.getPlayerId(), player.getSeat(), player.getPlayerName()));
                        }
                    }
                    
                    // 部屋の他のプレイヤーに通知
                    broadcastToRoom(roomId, String.format("type=PLAYER_JOINED playerId=%s seat=%d playerName=%s", 
                            playerId, seat, playerName), playerId);
                    
                    logger.info("Player {} joined room {} (seat {})", playerId, roomId, seat);
                }
            } else {
                if (existingRoom.isFull()) {
                    sendError(session, "ROOM_FULL", "Room is full");
                } else {
                    sendError(session, "JOIN_FAILED", "Could not join room");
                }
            }
        } else {
            // 部屋が存在しない場合は作成処理
            int seats = Integer.parseInt(params.getOrDefault("seats", "4"));
            RoomManager.GameRoom room;
            
            // ruleSetIdが指定されている場合は新しいルールシステムを使用
            if (params.containsKey("ruleSetId")) {
                String ruleSetId = params.get("ruleSetId");
                RuleSet ruleSet = ruleService.getRuleSet(ruleSetId);
                
                if (ruleSet == null) {
                    // ルールセットが見つからない場合はデフォルトを使用
                    logger.warn("Rule set not found: {}, using default", ruleSetId);
                    ruleSet = ruleService.getDefaultRuleSet();
                }
                
                room = roomManager.createRoomWithIdAndRuleSet(roomId, seats, ruleSet);
                logger.info("Room created with RuleSet: {}", ruleSet.getName());
            } else {
                // 旧システム（後方互換性のため）
                GameRule rule = new GameRule();
                rule.setEnableEightCut(Boolean.parseBoolean(params.getOrDefault("enableEightCut", "false")));
                rule.setEnableRevolution(Boolean.parseBoolean(params.getOrDefault("enableRevolution", "false")));
                rule.setEnableJBack(Boolean.parseBoolean(params.getOrDefault("enableJBack", "false")));
                rule.setEnableSequence(Boolean.parseBoolean(params.getOrDefault("enableSequence", "false")));
                
                room = roomManager.createRoomWithId(roomId, seats, rule);
                logger.info("Room created with GameRule (legacy mode)");
            }
            
            // 作成者を自動的に参加させる（HOSTとして）
            boolean joined = roomManager.joinRoom(roomId, playerId, playerName, PlayerType.HOST);
            if (joined) {
                sendMessage(session, String.format("type=ROOM_CREATED roomId=%s", roomId));
                sendMessage(session, String.format("type=JOINED roomId=%s playerId=%s seat=1 playerName=%s", roomId, playerId, playerName));
                logger.info("Room {} created and joined by player {}", roomId, playerId);
            } else {
                sendError(session, "ROOM_CREATION_FAILED", "Could not create and join room");
            }
        }
    }

    /**
     * 自動プレイの切り替え
     */
    private void handleAutoPlayToggle(WebSocketSession session, Map<String, String> params) throws IOException {
        String playerId = findPlayerIdBySession(session.getId());
        
        if (playerId == null || playerId.equals("unknown")) {
            sendError(session, "NOT_AUTHENTICATED", "Player not authenticated");
            return;
        }
        
        String enable = params.getOrDefault("enable", "true");
        if ("true".equals(enable)) {
            autoPlayAgent.enableAutoPlay(playerId);
            MessageDto.AutoPlayEnabledMessage msg = new MessageDto.AutoPlayEnabledMessage(
                playerId, "Auto play enabled"
            );
            sendJsonMessage(session, msg);
        } else {
            autoPlayAgent.disableAutoPlay(playerId);
            MessageDto.AutoPlayDisabledMessage msg = new MessageDto.AutoPlayDisabledMessage(
                playerId, "Auto play disabled"
            );
            sendJsonMessage(session, msg);
        }
    }
    
    /**
     * 自動プレイでのカード出し処理
     */
    private void handleAutoPlay(String playerId, String move, String roomId) {
        try {
            GameEngine.GameContext gameContext = gameStates.get(roomId);
            if (gameContext == null) {
                logger.warn("Game context not found for auto play in room {}", roomId);
                return;
            }
            
            // 通常のプレイ処理と同じ
            GameEngine.GameResult result = gameEngine.applyMove(playerId, move, gameContext);
            
            if (result.isSuccess()) {
                // プレイヤーが上がったときの順位を記録
                if (result.isPlayerFinished()) {
                    RoomManager.GameRoom room = roomManager.getRoom(roomId);
                    String playerName = playerId;
                    if (room != null) {
                        RoomManager.Player player = room.getPlayers().values().stream()
                                .filter(p -> p.getPlayerId().equals(playerId))
                                .findFirst()
                                .orElse(null);
                        if (player != null) {
                            playerName = player.getPlayerName();
                        }
                    }
                    logger.info("プレイヤー {} が {}位で終了", playerName, result.getPlayerRank());
                }
                
                // ゲーム終了のログ出力
                if (result.isGameFinished()) {
                    logger.info("ゲーム終了");
                }
                
                // JSON形式でゲーム状態を全プレイヤーに送信
                broadcastGameState(roomId, gameContext, result);
                
                // 次のプレイヤーも自動プレイかチェック
                autoPlayAgent.checkAndScheduleAutoPlay(roomId, gameContext.getCurrentPlayerId(), gameContext);
                
                logger.info("Auto player {} played {} in room {}", playerId, move, roomId);
            } else {
                logger.warn("Auto play failed for player {} in room {}: {}", playerId, roomId, result.getMessage());
            }
        } catch (IOException e) {
            logger.error("Failed to handle auto play: {}", e.getMessage(), e);
        }
    }
    
    /**
     * 自動プレイでのパス処理
     */
    private void handleAutoPass(String playerId, String roomId) {
        try {
            GameEngine.GameContext gameContext = gameStates.get(roomId);
            if (gameContext == null) {
                logger.warn("Game context not found for auto pass in room {}", roomId);
                return;
            }
            
            // 通常のパス処理と同じ
            GameEngine.GameResult result = gameEngine.processPass(playerId, gameContext);
            
            if (result.isSuccess()) {
                // ゲーム終了のログ出力
                if (result.isGameFinished()) {
                    logger.info("ゲーム終了（自動パス）");
                }
                
                // JSON形式でゲーム状態を全プレイヤーに送信
                broadcastGameState(roomId, gameContext, result);
                
                // 次のプレイヤーも自動プレイかチェック
                autoPlayAgent.checkAndScheduleAutoPlay(roomId, gameContext.getCurrentPlayerId(), gameContext);
                
                logger.info("Auto player {} passed in room {}", playerId, roomId);
            } else {
                logger.warn("Auto pass failed for player {} in room {}: {}", playerId, roomId, result.getMessage());
            }
        } catch (IOException e) {
            logger.error("Failed to handle auto pass: {}", e.getMessage(), e);
        }
    }

    /**
     * UPDATE_RULESETメッセージ処理
     * ホストのみがルールセットを変更可能
     */
    private void handleUpdateRuleSet(WebSocketSession session, Map<String, String> params) throws IOException {
        String playerId = findPlayerIdBySession(session.getId());
        if (playerId == null || playerId.equals("unknown")) {
            sendError(session, "NOT_AUTHENTICATED", "Player not authenticated");
            return;
        }
        
        // プレイヤーが参加している部屋を検索
        RoomManager.GameRoom room = roomManager.findRoomByPlayer(playerId);
        if (room == null) {
            sendError(session, "NOT_IN_ROOM", "Player is not in any room");
            return;
        }
        
        // ホストかどうかチェック
        if (!room.isHost(playerId)) {
            sendError(session, "PERMISSION_DENIED", "Only the host can change the ruleset");
            return;
        }
        
        // ゲーム開始後は変更不可
        if (room.getState() != RoomManager.GameState.WAITING) {
            sendError(session, "GAME_ALREADY_STARTED", "Cannot change ruleset after game has started");
            return;
        }
        
        // 新しいルールセットIDを取得
        String newRuleSetId = params.get("ruleSetId");
        if (newRuleSetId == null || newRuleSetId.isEmpty()) {
            sendError(session, "MISSING_RULESET_ID", "RuleSet ID is required");
            return;
        }
        
        // ルールセットを取得
        RuleSet newRuleSet = ruleService.getRuleSet(newRuleSetId);
        if (newRuleSet == null) {
            sendError(session, "RULESET_NOT_FOUND", "RuleSet not found: " + newRuleSetId);
            return;
        }
        
        // ルールセットを更新
        boolean success = roomManager.updateRoomRuleSet(room.getRoomId(), playerId, newRuleSet);
        if (!success) {
            sendError(session, "UPDATE_FAILED", "Failed to update ruleset");
            return;
        }
        
        // 更新成功メッセージを作成
        MessageDto.RuleSetUpdatedMessage updateMsg = new MessageDto.RuleSetUpdatedMessage(
            room.getRoomId(),
            newRuleSet.getId(),
            newRuleSet.getName(),
            "RuleSet updated successfully",
            playerId
        );
        
        // 部屋の全プレイヤーに通知
        broadcastJsonToRoom(room.getRoomId(), updateMsg, null);
        
        logger.info("RuleSet updated for room {} by host {}: {}", 
            room.getRoomId(), playerId, newRuleSet.getName());
    }

    /**
     * HEARTBEATメッセージ処理
     */
    private void handleHeartbeat(WebSocketSession session, Map<String, String> params) throws IOException {
        sendMessage(session, "type=PONG");
    }

    /**
     * エラーメッセージ送信（JSON形式）
     */
    private void sendError(WebSocketSession session, String code, String message) throws IOException {
        MessageDto.ErrorMessage error = new MessageDto.ErrorMessage(code, message);
        sendJsonMessage(session, error);
    }

    /**
     * メッセージ送信
     */
    private void sendMessage(WebSocketSession session, String message) throws IOException {
        if (session.isOpen()) {
            session.sendMessage(new TextMessage(message));
            logger.debug("Sent message to {}: {}", session.getId(), message);
        }
    }

    /**
     * JSON形式でゲーム状態を送信
     */
    private void sendGameStateJson(WebSocketSession session, GameStateMessage gameState) throws IOException {
        sendJsonMessage(session, gameState);
    }
    
    /**
     * 汎用JSON形式メッセージ送信
     */
    private void sendJsonMessage(WebSocketSession session, Object message) throws IOException {
        if (session.isOpen()) {
            try {
                String json = objectMapper.writeValueAsString(message);
                session.sendMessage(new TextMessage(json));
                logger.debug("Sent JSON message to {}: {}", session.getId(), message.getClass().getSimpleName());
            } catch (Exception e) {
                logger.error("Failed to serialize message to JSON", e);
                throw new IOException("JSON serialization failed", e);
            }
        }
    }

    /**
     * 部屋の全プレイヤーにゲーム状態をJSON形式で送信
     */
    private void broadcastGameState(String roomId, GameEngine.GameContext gameContext, GameEngine.GameResult result) throws IOException {
        RoomManager.GameRoom room = roomManager.getRoom(roomId);
        if (room == null) {
            logger.warn("Room not found: {}", roomId);
            return;
        }

        // プレイヤー名とCPU情報を収集
        Map<String, String> playerNames = new HashMap<>();
        Map<String, Boolean> cpuPlayers = new HashMap<>();
        
        for (RoomManager.Player player : room.getPlayers().values()) {
            playerNames.put(player.getPlayerId(), player.getPlayerName());
            cpuPlayers.put(player.getPlayerId(), autoPlayAgent.isAutoPlay(player.getPlayerId()));
        }

        // 各プレイヤーに個別のゲーム状態を送信
        for (RoomManager.Player player : room.getPlayers().values()) {
            String playerId = player.getPlayerId();
            String sessionId = playerSessions.get(playerId);
            
            if (sessionId != null) {
                WebSocketSession session = sessions.get(sessionId);
                if (session != null && session.isOpen()) {
                    try {
                        // プレイヤー専用のゲーム状態を構築
                        GameStateMessage gameState = GameStateBuilder
                                .create(gameContext, playerId, playerNames, cpuPlayers)
                                .withResult(result)
                                .build();
                        
                        sendGameStateJson(session, gameState);
                    } catch (Exception e) {
                        logger.error("Failed to send game state to player {}", playerId, e);
                    }
                }
            }
        }
    }

    /**
     * セッションIDからプレイヤーIDを取得
     */
    private String findPlayerIdBySession(String sessionId) {
        return playerSessions.entrySet().stream()
                .filter(entry -> entry.getValue().equals(sessionId))
                .map(Map.Entry::getKey)
                .findFirst()
                .orElse("unknown");
    }



    /**
     * 部屋の全プレイヤーにメッセージを送信
     */
    private void broadcastToRoom(String roomId, String message, String excludePlayerId) throws IOException {
        RoomManager.GameRoom room = roomManager.getRoom(roomId);
        if (room == null) return;

        for (RoomManager.Player player : room.getPlayers().values()) {
            if (excludePlayerId == null || !player.getPlayerId().equals(excludePlayerId)) {
                String sessionId = playerSessions.get(player.getPlayerId());
                if (sessionId != null) {
                    WebSocketSession playerSession = sessions.get(sessionId);
                    if (playerSession != null && playerSession.isOpen()) {
                        sendMessage(playerSession, message);
                    }
                }
            }
        }
    }
    
    /**
     * 部屋の全プレイヤーにJSONメッセージを送信
     */
    private void broadcastJsonToRoom(String roomId, Object message, String excludePlayerId) throws IOException {
        RoomManager.GameRoom room = roomManager.getRoom(roomId);
        if (room == null) return;

        for (RoomManager.Player player : room.getPlayers().values()) {
            if (excludePlayerId == null || !player.getPlayerId().equals(excludePlayerId)) {
                String sessionId = playerSessions.get(player.getPlayerId());
                if (sessionId != null) {
                    WebSocketSession playerSession = sessions.get(sessionId);
                    if (playerSession != null && playerSession.isOpen()) {
                        sendJsonMessage(playerSession, message);
                    }
                }
            }
        }
    }

}