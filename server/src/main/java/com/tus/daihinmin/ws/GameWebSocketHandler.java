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

import com.tus.daihinmin.engine.AutoPlayAgent;
import com.tus.daihinmin.engine.GameEngine;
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
    
    // セッション管理（sessionId -> WebSocketSession）
    private final Map<String, WebSocketSession> sessions = new ConcurrentHashMap<>();
    
    // プレイヤー管理（playerId -> sessionId）
    private final Map<String, String> playerSessions = new ConcurrentHashMap<>();
    
    // ゲーム状態管理（roomId -> GameContext）
    private final Map<String, GameEngine.GameContext> gameStates = new ConcurrentHashMap<>();

    public GameWebSocketHandler(SessionManager sessionManager, RoomManager roomManager, GameEngine gameEngine, AutoPlayAgent autoPlayAgent) {
        this.sessionManager = sessionManager;
        this.roomManager = roomManager;
        this.gameEngine = gameEngine;
        this.autoPlayAgent = autoPlayAgent;
        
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
            // メッセージをパース（KEY=VALUE形式）
            Map<String, String> params = parseMessage(payload);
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
                case "AUTO_PLAY" -> handleAutoPlayToggle(session, params);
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
     * メッセージをパース（KEY=VALUE形式）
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
        
        // WELCOME応答
        sendMessage(session, String.format("type=WELCOME playerId=%s resumeToken=%s", 
                playerId, responseResumeToken));
    }

    /**
     * CREATE_ROOMメッセージ処理
     */
    private void handleCreateRoom(WebSocketSession session, Map<String, String> params) throws IOException {
        String playerId = findPlayerIdBySession(session.getId());
        if (playerId == null || playerId.equals("unknown")) {
            sendMessage(session, "player unknown error");
            sendError(session, "NOT_AUTHENTICATED", "Player not authenticated");
            return;
        }
        
        // 既に別の部屋に参加していないかチェック
        RoomManager.GameRoom currentRoom = roomManager.findRoomByPlayer(playerId);
        if (currentRoom != null) {
            sendMessage(session, "already in room error");
            sendError(session, "ALREADY_IN_ROOM", 
                    String.format("Already in room %s", currentRoom.getRoomId()));
            return;
        }
        
        // RoomManagerで部屋作成
        int seats = Integer.parseInt(params.getOrDefault("seats", "4"));
        
        if (!params.containsKey("roomId")) {
            sendMessage(session, "no roomId error");
            sendError(session, "NO_ROOM_ID", "Room ID cannot be blank");
            return;
        }

        String roomId = params.getOrDefault("roomId", "defaultId");
        String ruleset = params.getOrDefault("ruleset", "MVP");
        
        RoomManager.GameRoom room = roomManager.createRoomWithId(roomId, seats, ruleset);
        
        sendMessage(session, "function called");
        
        // 作成者を自動的に参加させる
        String playerName = params.getOrDefault("name", "Player");
        
        sendMessage(session, "function called1");
        
        boolean joined = roomManager.joinRoom(roomId, playerId, playerName, PlayerType.HOST);
        sendMessage(session, "function called2");
        if (joined) {
            sendMessage(session, String.format("type=ROOM_CREATED roomId=%s", roomId));
            sendMessage(session, String.format("type=JOINED roomId=%s playerId=%s seat=1 playerName=%s", roomId, playerId, playerName));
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
        String playerName = "Player";
        
        boolean joined = roomManager.joinRoom(roomId, playerId, playerName, PlayerType.GUEST);
        if (joined) {
            RoomManager.GameRoom room = roomManager.getRoom(roomId);
            if (room != null) {
                // 座席番号を取得（簡略化のため参加順で決定）
                int seat = room.getPlayers().size();
                    sendMessage(session, String.format("type=JOINED roomId=%s playerId=%s seat=%d playerName=%s", 
                            roomId, playerId, seat, playerName));
                    
                    // 部屋の他のプレイヤーに通知
                    broadcastToRoom(roomId, String.format("type=PLAYER_JOINED playerId=%s seat=%d playerName=%s", 
                            playerId, seat, playerName), playerId);                logger.info("Player {} joined room {} (seat {})", playerId, roomId, seat);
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
        GameEngine.GameContext gameContext = gameEngine.initializeGame(roomId, seats, playerIds);
        gameStates.put(roomId, gameContext);
        
        // 全プレイヤーに手札を配布
        for (Map.Entry<String, List<com.tus.daihinmin.engine.Card>> entry : gameContext.getPlayerHands().entrySet()) {
            String playerId = entry.getKey();
            List<com.tus.daihinmin.engine.Card> hand = entry.getValue();
            
            String handStr = hand.stream()
                    .map(com.tus.daihinmin.engine.Card::toString)
                    .collect(java.util.stream.Collectors.joining(","));
            
            String sessionId = playerSessions.get(playerId);
            if (sessionId != null) {
                WebSocketSession playerSession = sessions.get(sessionId);
                if (playerSession != null && playerSession.isOpen()) {
                    // 現在のプレイヤー名を取得
                    RoomManager.Player currentPlayer = room.getPlayers().values().stream()
                            .filter(p -> p.getPlayerId().equals(gameContext.getCurrentPlayerId()))
                            .findFirst()
                            .orElse(null);
                    String currentPlayerName = currentPlayer != null ? currentPlayer.getPlayerName() : gameContext.getCurrentPlayerId();
                    
                    sendMessage(playerSession, String.format("type=GAME_STARTED roomId=%s hand=%s currentPlayer=%s currentPlayerName=%s", 
                            roomId, handStr, gameContext.getCurrentPlayerId(), currentPlayerName));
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
            // プレイヤー名を取得
            RoomManager.GameRoom room = roomManager.getRoom(roomId);
            String playerName = playerId;
            String currentPlayerName = gameContext.getCurrentPlayerId();
            
            if (room != null) {
                RoomManager.Player player = room.getPlayers().values().stream()
                        .filter(p -> p.getPlayerId().equals(playerId))
                        .findFirst()
                        .orElse(null);
                if (player != null) {
                    playerName = player.getPlayerName();
                }
                
                RoomManager.Player currentPlayer = room.getPlayers().values().stream()
                        .filter(p -> p.getPlayerId().equals(gameContext.getCurrentPlayerId()))
                        .findFirst()
                        .orElse(null);
                if (currentPlayer != null) {
                    currentPlayerName = currentPlayer.getPlayerName();
                }
            }
            
            // ゲーム状態情報を追加
            String gameStatus = String.format("revolution=%s jback=%s sequence=%s", 
                    gameContext.isRevolutionActive(), 
                    gameContext.isJBackActive(), 
                    gameContext.isSequenceActive());
            
            logger.info("送信するgameStatus: {}", gameStatus);
            logger.info("  revolution={}, jback={}, sequence={}", 
                    gameContext.isRevolutionActive(), 
                    gameContext.isJBackActive(), 
                    gameContext.isSequenceActive());
            
            // 成功時は全プレイヤーに通知
            broadcastToRoom(roomId, String.format("type=MOVE_PLAYED by=%s byName=%s move=%s currentPlayer=%s currentPlayerName=%s gameStatus=%s", 
                    playerId, playerName, move, gameContext.getCurrentPlayerId(), currentPlayerName, gameStatus), null);
            
            // 特別な効果の通知
            if (result.isJBackTriggered()) {
                logger.info("Jバック効果が発動: {}", gameContext.isJBackActive());
                broadcastToRoom(roomId, String.format("type=SPECIAL_EFFECT effect=JBACK active=%s", gameContext.isJBackActive()), null);
            }
            if (result.isEightCutTriggered()) {
                logger.info("8切り効果が発動");
                broadcastToRoom(roomId, "type=SPECIAL_EFFECT effect=EIGHT_CUT", null);
            }
            if (result.isRevolutionTriggered()) {
                logger.info("革命効果が発動: {}", gameContext.isRevolutionActive());
                broadcastToRoom(roomId, String.format("type=SPECIAL_EFFECT effect=REVOLUTION active=%s", gameContext.isRevolutionActive()), null);
            }
            if (result.isSkipTriggered()) {
                int skipCount = gameContext.getSkipCount();
                logger.info("スキップ効果が発動: {} 人スキップ", skipCount);
                broadcastToRoom(roomId, String.format("type=SPECIAL_EFFECT effect=SKIP count=%d", skipCount), null);
            }
            
            // プレイヤーが上がったときの順位通知
            if (result.isPlayerFinished()) {
                logger.info("プレイヤー {} が {}位で終了", playerName, result.getPlayerRank());
                logger.info("PLAYER_FINISHEDメッセージを送信: playerId={}, playerName={}, rank={}", playerId, playerName, result.getPlayerRank());
                broadcastToRoom(roomId, String.format("type=PLAYER_FINISHED playerId=%s playerName=%s rank=%d", 
                        playerId, playerName, result.getPlayerRank()), null);
            }
            
            // ゲーム終了の通知
            if (result.isGameFinished()) {
                logger.info("ゲーム終了");
                // 最終順位を計算（最後に残ったプレイヤー）
                for (String pid : gameContext.getPlayerOrder()) {
                    if (!gameContext.getPlayerRankings().containsKey(pid)) {
                        gameContext.setPlayerRanking(pid, 4); // 4位
                        break;
                    }
                }
                broadcastToRoom(roomId, "type=GAME_FINISHED", null);
                broadcastToRoom(roomId, String.format("type=FINAL_RANKINGS rankings=%s", 
                        formatRankings(gameContext, roomId)), null);
            }
            
            // プレイヤーの残り手札数を通知
            List<com.tus.daihinmin.engine.Card> playerHand = gameContext.getPlayerHands().get(playerId);
            int remainingCards = playerHand != null ? playerHand.size() : 0;
            
            broadcastToRoom(roomId, String.format("type=CARDS_REMAINING playerId=%s count=%d", 
                    playerId, remainingCards), null);
            
            // プレイヤー行動情報を送信
            broadcastPlayerActions(roomId);
            
            // 次のプレイヤーも自動プレイかチェック
            autoPlayAgent.checkAndScheduleAutoPlay(roomId, gameContext.getCurrentPlayerId(), gameContext);
            
            logger.info("Player {} played {} in room {}", playerId, move, roomId);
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
            // 場がクリアされたかチェック
            boolean fieldCleared = result.getMessage().contains("Field cleared");
            
            // プレイヤー名を取得
            RoomManager.GameRoom room = roomManager.getRoom(roomId);
            String playerName = playerId;
            String currentPlayerName = gameContext.getCurrentPlayerId();
            
            if (room != null) {
                RoomManager.Player player = room.getPlayers().values().stream()
                        .filter(p -> p.getPlayerId().equals(playerId))
                        .findFirst()
                        .orElse(null);
                if (player != null) {
                    playerName = player.getPlayerName();
                }
                
                RoomManager.Player currentPlayer = room.getPlayers().values().stream()
                        .filter(p -> p.getPlayerId().equals(gameContext.getCurrentPlayerId()))
                        .findFirst()
                        .orElse(null);
                if (currentPlayer != null) {
                    currentPlayerName = currentPlayer.getPlayerName();
                }
            }
            
            // ゲーム状態情報を追加
            String gameStatus = String.format("revolution=%s jback=%s sequence=%s", 
                    gameContext.isRevolutionActive(), 
                    gameContext.isJBackActive(), 
                    gameContext.isSequenceActive());
            
            // 成功時は全プレイヤーに通知
            String message = String.format("type=MOVE_PLAYED by=%s byName=%s move=PASS currentPlayer=%s currentPlayerName=%s gameStatus=%s", 
                    playerId, playerName, gameContext.getCurrentPlayerId(), currentPlayerName, gameStatus);
            
            // 場がクリアされた場合は特別なメッセージも送信
            if (fieldCleared) {
                broadcastToRoom(roomId, "type=FIELD_CLEARED", null);
            }
            
            broadcastToRoom(roomId, message, null);
            
            // ゲーム終了の通知
            if (result.isGameFinished()) {
                logger.info("ゲーム終了");
                broadcastToRoom(roomId, "type=GAME_FINISHED", null);
                broadcastToRoom(roomId, String.format("type=FINAL_RANKINGS rankings=%s", 
                        formatRankings(gameContext, roomId)), null);
            }
            
            // プレイヤー行動情報を送信
            broadcastPlayerActions(roomId);
            
            // 次のプレイヤーも自動プレイかチェック
            autoPlayAgent.checkAndScheduleAutoPlay(roomId, gameContext.getCurrentPlayerId(), gameContext);
            
            logger.info("Player {} passed in room {}", playerId, roomId);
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
            String ruleset = params.getOrDefault("ruleset", "MVP");
            
            RoomManager.GameRoom room = roomManager.createRoomWithId(roomId, seats, ruleset);
            
            // 作成者を自動的に参加させる
            boolean joined = roomManager.joinRoom(roomId, playerId, playerName, PlayerType.GUEST);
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
            sendMessage(session, String.format("type=AUTO_PLAY_ENABLED playerId=%s", playerId));
        } else {
            autoPlayAgent.disableAutoPlay(playerId);
            sendMessage(session, String.format("type=AUTO_PLAY_DISABLED playerId=%s", playerId));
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
                // プレイヤー名を取得
                RoomManager.GameRoom room = roomManager.getRoom(roomId);
                String playerName = playerId;
                String currentPlayerName = gameContext.getCurrentPlayerId();
                
                if (room != null) {
                    RoomManager.Player player = room.getPlayers().values().stream()
                            .filter(p -> p.getPlayerId().equals(playerId))
                            .findFirst()
                            .orElse(null);
                    if (player != null) {
                        playerName = player.getPlayerName();
                    }
                    
                    RoomManager.Player currentPlayer = room.getPlayers().values().stream()
                            .filter(p -> p.getPlayerId().equals(gameContext.getCurrentPlayerId()))
                            .findFirst()
                            .orElse(null);
                    if (currentPlayer != null) {
                        currentPlayerName = currentPlayer.getPlayerName();
                    }
                }
                
                // ゲーム状態情報を追加
                String gameStatus = String.format("revolution=%s jback=%s sequence=%s", 
                        gameContext.isRevolutionActive(), 
                        gameContext.isJBackActive(), 
                        gameContext.isSequenceActive());
                
                // 成功時は全プレイヤーに通知
                broadcastToRoom(roomId, String.format("type=MOVE_PLAYED by=%s byName=%s move=%s currentPlayer=%s currentPlayerName=%s gameStatus=%s", 
                        playerId, playerName, move, gameContext.getCurrentPlayerId(), currentPlayerName, gameStatus), null);
                
                // 特別な効果の通知
                if (result.isJBackTriggered()) {
                    logger.info("Jバック効果が発動: {}", gameContext.isJBackActive());
                    broadcastToRoom(roomId, String.format("type=SPECIAL_EFFECT effect=JBACK active=%s", gameContext.isJBackActive()), null);
                }
                if (result.isEightCutTriggered()) {
                    logger.info("8切り効果が発動");
                    broadcastToRoom(roomId, "type=SPECIAL_EFFECT effect=EIGHT_CUT", null);
                }
                if (result.isRevolutionTriggered()) {
                    logger.info("革命効果が発動: {}", gameContext.isRevolutionActive());
                    broadcastToRoom(roomId, String.format("type=SPECIAL_EFFECT effect=REVOLUTION active=%s", gameContext.isRevolutionActive()), null);
                }
                if (result.isSkipTriggered()) {
                    int skipCount = gameContext.getSkipCount();
                    logger.info("スキップ効果が発動: {} 人スキップ", skipCount);
                    broadcastToRoom(roomId, String.format("type=SPECIAL_EFFECT effect=SKIP count=%d", skipCount), null);
                }
                
                // プレイヤーが上がったときの順位通知
                if (result.isPlayerFinished()) {
                    logger.info("プレイヤー {} が {}位で終了", playerName, result.getPlayerRank());
                    logger.info("PLAYER_FINISHEDメッセージを送信: playerId={}, playerName={}, rank={}", playerId, playerName, result.getPlayerRank());
                    broadcastToRoom(roomId, String.format("type=PLAYER_FINISHED playerId=%s playerName=%s rank=%d", 
                            playerId, playerName, result.getPlayerRank()), null);
                }
                
                // ゲーム終了の通知
                if (result.isGameFinished()) {
                    logger.info("ゲーム終了");
                    // 最終順位を計算（最後に残ったプレイヤー）
                    for (String pid : gameContext.getPlayerOrder()) {
                        if (!gameContext.getPlayerRankings().containsKey(pid)) {
                            gameContext.setPlayerRanking(pid, 4); // 4位
                            break;
                        }
                    }
                    broadcastToRoom(roomId, "type=GAME_FINISHED", null);
                    broadcastToRoom(roomId, String.format("type=FINAL_RANKINGS rankings=%s", 
                            formatRankings(gameContext, roomId)), null);
                }
                
                // プレイヤーの残り手札数を通知
                List<com.tus.daihinmin.engine.Card> playerHand = gameContext.getPlayerHands().get(playerId);
                int remainingCards = playerHand != null ? playerHand.size() : 0;
                
                broadcastToRoom(roomId, String.format("type=CARDS_REMAINING playerId=%s count=%d", 
                        playerId, remainingCards), null);
                
                // プレイヤー行動情報を送信
                broadcastPlayerActions(roomId);
                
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
                // プレイヤー名を取得
                RoomManager.GameRoom room = roomManager.getRoom(roomId);
                String playerName = playerId;
                String currentPlayerName = gameContext.getCurrentPlayerId();
                
                if (room != null) {
                    RoomManager.Player player = room.getPlayers().values().stream()
                            .filter(p -> p.getPlayerId().equals(playerId))
                            .findFirst()
                            .orElse(null);
                    if (player != null) {
                        playerName = player.getPlayerName();
                    }
                    
                    RoomManager.Player currentPlayer = room.getPlayers().values().stream()
                            .filter(p -> p.getPlayerId().equals(gameContext.getCurrentPlayerId()))
                            .findFirst()
                            .orElse(null);
                    if (currentPlayer != null) {
                        currentPlayerName = currentPlayer.getPlayerName();
                    }
                }
                
                // ゲーム状態情報を追加
                String gameStatus = String.format("revolution=%s jback=%s sequence=%s", 
                        gameContext.isRevolutionActive(), 
                        gameContext.isJBackActive(), 
                        gameContext.isSequenceActive());
                
                // 成功時は全プレイヤーに通知
                broadcastToRoom(roomId, String.format("type=MOVE_PLAYED by=%s byName=%s move=PASS currentPlayer=%s currentPlayerName=%s gameStatus=%s", 
                        playerId, playerName, gameContext.getCurrentPlayerId(), currentPlayerName, gameStatus), null);
                
                // ゲーム終了の通知
                if (result.isGameFinished()) {
                    logger.info("ゲーム終了（自動パス）");
                    broadcastToRoom(roomId, "type=GAME_FINISHED", null);
                    broadcastToRoom(roomId, String.format("type=FINAL_RANKINGS rankings=%s", 
                            formatRankings(gameContext, roomId)), null);
                }
                
                // プレイヤー行動情報を送信
                broadcastPlayerActions(roomId);
                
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
     * HEARTBEATメッセージ処理
     */
    private void handleHeartbeat(WebSocketSession session, Map<String, String> params) throws IOException {
        sendMessage(session, "type=PONG");
    }

    /**
     * エラーメッセージ送信
     */
    private void sendError(WebSocketSession session, String code, String message) throws IOException {
        sendMessage(session, String.format("type=ERROR code=%s msg=\"%s\"", code, message));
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
            if (!player.getPlayerId().equals(excludePlayerId)) {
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
     * プレイヤーの最新行動情報を送信
     */
    private void broadcastPlayerActions(String roomId) throws IOException {
        RoomManager.GameRoom room = roomManager.getRoom(roomId);
        GameEngine.GameContext gameContext = gameStates.get(roomId);
        
        if (room == null || gameContext == null) return;
        
        Map<String, String> playerActions = gameContext.getPlayerLastActions();
        
        for (RoomManager.Player player : room.getPlayers().values()) {
            String lastAction = playerActions.getOrDefault(player.getPlayerId(), "待機中");
            
            String actionMessage = String.format("type=PLAYER_ACTION playerId=%s playerName=%s action=%s", 
                    player.getPlayerId(), player.getPlayerName(), lastAction);
            
            broadcastToRoom(roomId, actionMessage, null);
        }
    }
    
    /**
     * 順位情報を文字列形式に変換（空白区切りプロトコル対応）
     * 形式: playerId1:rank1,playerId2:rank2,...
     */
    private String formatRankings(GameEngine.GameContext gameContext, String roomId) {
        Map<String, Integer> rankings = gameContext.getPlayerRankings();
        RoomManager.GameRoom room = roomManager.getRoom(roomId);
        
        StringBuilder sb = new StringBuilder();
        boolean first = true;
        
        for (Map.Entry<String, Integer> entry : rankings.entrySet()) {
            if (!first) {
                sb.append(",");
            }
            first = false;
            
            String playerId = entry.getKey();
            int rank = entry.getValue();
            
            // プレイヤー名を取得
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
            
            sb.append(playerId).append(":").append(rank).append(":").append(playerName);
        }
        
        return sb.toString();
    }
}