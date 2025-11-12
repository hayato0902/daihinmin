package com.tus.daihinmin.engine;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import com.tus.daihinmin.rules.GameRule;
import com.tus.daihinmin.rules.model.RuleSet;
import org.springframework.stereotype.Component;

/**
 * 部屋管理
 * 部屋作成・参加・開始・状態管理を担当
 */
@Component
public class RoomManager {
    
    // roomId -> GameRoom
    private final Map<String, GameRoom> rooms = new ConcurrentHashMap<>();
    
    /**
     * 新しい部屋を作成
     */
    public GameRoom createRoom(int maxSeats, GameRule rule) {
        String roomId = generateRoomId();
        GameRoom room = new GameRoom(roomId, maxSeats, rule);
        rooms.put(roomId, room);
        return room;
    }
    
    /**
     * 新しい部屋を作成（RuleSet版）
     */
    public GameRoom createRoomWithRuleSet(int maxSeats, RuleSet ruleSet) {
        String roomId = generateRoomId();
        GameRoom room = new GameRoom(roomId, maxSeats, ruleSet);
        rooms.put(roomId, room);
        return room;
    }
    
    /**
     * 指定IDで新しい部屋を作成
     */
    public GameRoom createRoomWithId(String roomId, int maxSeats, GameRule rule) {
        GameRoom room = new GameRoom(roomId, maxSeats, rule);
        rooms.put(roomId, room);
        return room;
    }
    
    /**
     * 指定IDで新しい部屋を作成（RuleSet版）
     */
    public GameRoom createRoomWithIdAndRuleSet(String roomId, int maxSeats, RuleSet ruleSet) {
        GameRoom room = new GameRoom(roomId, maxSeats, ruleSet);
        rooms.put(roomId, room);
        return room;
    }
    
    /**
     * 部屋に参加
     */
    public boolean joinRoom(String roomId, String playerId, String playerName, PlayerType type) {
        GameRoom room = rooms.get(roomId);
        if (room == null || room.isFull()) {
            return false;
        }
        return room.addPlayer(playerId, playerName, type);
    }
    
    /**
     * 部屋を取得
     */
    public GameRoom getRoom(String roomId) {
        return rooms.get(roomId);
    }
    
    /**
     * 部屋を削除
     */
    public void removeRoom(String roomId) {
        rooms.remove(roomId);
    }
    
    /**
     * 部屋のルールセットを更新（ホストのみ可能）
     * 
     * @param roomId 部屋ID
     * @param playerId プレイヤーID
     * @param newRuleSet 新しいルールセット
     * @return 更新成功時true、失敗時false
     */
    public boolean updateRoomRuleSet(String roomId, String playerId, RuleSet newRuleSet) {
        GameRoom room = rooms.get(roomId);
        if (room == null) {
            return false;
        }
        
        // ホストかどうかチェック
        if (!room.isHost(playerId)) {
            return false;
        }
        
        // ゲーム開始後は変更不可
        if (room.getState() != GameState.WAITING) {
            return false;
        }
        
        // 既存のプレイヤー情報を保持しながら部屋を再作成
        GameRoom newRoom = new GameRoom(roomId, room.getMaxSeats(), newRuleSet);
        
        // プレイヤー情報をコピー
        for (Map.Entry<Integer, Player> entry : room.getPlayers().entrySet()) {
            Player p = entry.getValue();
            newRoom.getPlayers().put(entry.getKey(), p);
        }
        
        // 開始リクエストもコピー
        for (String pId : room.getStartRequests()) {
            newRoom.addStartRequest(pId);
        }
        
        // 部屋を置き換え
        rooms.put(roomId, newRoom);
        
        return true;
    }
    
    /**
     * プレイヤーが参加している部屋を検索
     */
    public GameRoom findRoomByPlayer(String playerId) {
        for (GameRoom room : rooms.values()) {
            if (room.hasPlayer(playerId)) {
                return room;
            }
        }
        return null;
    }
    
    /**
     * プレイヤーを部屋から削除
     */
    public boolean removePlayerFromRoom(String roomId, String playerId) {
        GameRoom room = rooms.get(roomId);
        if (room != null) {
            return room.removePlayer(playerId);
        }
        return false;
    }
    
    /**
     * 部屋ID生成
     */
    private String generateRoomId() {
        return "R" + System.currentTimeMillis();
    }
    
    /**
     * ゲーム部屋情報
     */
    public static class GameRoom {
        private final String roomId;
        private final int maxSeats;
        private final GameRule rule;
        private final RuleSet ruleSet;
        private final Map<Integer, Player> players = new ConcurrentHashMap<>();
        private final Set<String> startRequests = new HashSet<>();
        private GameState state = GameState.WAITING;
        
        public GameRoom(String roomId, int maxSeats, GameRule rule) {
            this.roomId = roomId;
            this.maxSeats = maxSeats;
            this.rule = rule;
            this.ruleSet = null;
        }
        
        public GameRoom(String roomId, int maxSeats, RuleSet ruleSet) {
            this.roomId = roomId;
            this.maxSeats = maxSeats;
            this.rule = null;
            this.ruleSet = ruleSet;
        }
        
        public boolean addPlayer(String playerId, String playerName, PlayerType type) {
            // 既にプレイヤーが参加している場合はfalseを返す
            if (hasPlayer(playerId) || players.size() >= maxSeats) {
                return false;
            }
            
            int seat = players.size() + 1;
            players.put(seat, new Player(playerId, playerName, seat, PlayerState.WAITING, type));
            return true;
        }
        
        public boolean hasPlayer(String playerId) {
            return players.values().stream()
                    .anyMatch(player -> player.getPlayerId().equals(playerId));
        }
        
        public boolean isHost(String playerId) {
            // Check if the player exists in the room
            return players.values().stream()
                    .anyMatch(player -> player.getPlayerId().equals(playerId) && player.getType() == PlayerType.HOST);
        }
        
        /**
         * ルールセットを更新（ホストのみ可能）
         * 
         * @param playerId プレイヤーID
         * @param newRuleSet 新しいルールセット
         * @return 更新成功時true、失敗時false
         */
        public boolean updateRuleSet(String playerId, RuleSet newRuleSet) {
            // ホストかどうかチェック
            if (!isHost(playerId)) {
                return false;
            }
            
            // ゲーム開始後は変更不可
            if (state != GameState.WAITING) {
                return false;
            }
            
            // RuleSetを使用している部屋のみ更新可能
            if (this.ruleSet == null) {
                return false;
            }
            
            // 新しいRoomインスタンスを作成するのではなく、内部的に更新する必要がある
            // しかしruleSetフィールドがfinalなので、直接更新はできない
            // この制約があるため、updateRuleSetメソッドは使用できない設計となっている
            // 代わりに、部屋を再作成する必要がある
            return false;
        }

        
        public boolean removePlayer(String playerId) {
            return players.entrySet().removeIf(entry -> 
                    entry.getValue().getPlayerId().equals(playerId));
        }
        
        public boolean isFull() {
            return players.size() >= maxSeats;
        }
        
        public boolean canStart() {
            return players.size() == maxSeats && state == GameState.WAITING;
        }
        
        /**
         * プレイヤーがゲーム開始をリクエスト
         */
        public boolean addStartRequest(String playerId) {
            if (hasPlayer(playerId)) {
                startRequests.add(playerId);
                return true;
            }
            return false;
        }
        
        /**
         * 全員がゲーム開始をリクエストしたかチェック
         */
        public boolean allPlayersRequestedStart() {
            return isFull() && startRequests.size() == players.size();
        }
        
        /**
         * 開始リクエストをクリア
         */
        public void clearStartRequests() {
            startRequests.clear();
        }
        
        // Getters
        public String getRoomId() { return roomId; }
        public int getMaxSeats() { return maxSeats; }
        public GameRule getRule() {return rule;}
        public RuleSet getRuleSet() {return ruleSet;}
        public Map<Integer, Player> getPlayers() { return players; }
        public GameState getState() { return state; }
        public void setState(GameState state) { this.state = state; }
        public Set<String> getStartRequests() { return new HashSet<>(startRequests); }
        
        /**
         * ルールセットIDを取得
         */
        public String getRuleSetId() {
            if (ruleSet != null) {
                return ruleSet.getId();
            }
            return null;
        }
        
        /**
         * ルールセット名を取得
         */
        public String getRuleSetName() {
            if (ruleSet != null) {
                return ruleSet.getName();
            }
            return null;
        }
    }
    
    /**
     * プレイヤー情報
     */
    public static class Player {
        private final String playerId;
        private final String playerName;
        private final int seat;
        private final PlayerState state;
        private final PlayerType type;
        
        public Player(String playerId, String playerName, int seat, PlayerState state, PlayerType type) {
            this.playerId = playerId;
            this.playerName = playerName;
            this.seat = seat;
            this.state = state;
            this.type = type;
        }
        
        public String getPlayerId() { return playerId; }
        public String getPlayerName() { return playerName; }
        public int getSeat() { return seat; }
        public PlayerState getState() { return state; }
        public PlayerType getType() { return type;}
    }
    
    /**
     * ゲーム状態
     */
    public enum GameState {
        WAITING,    // 待機中
        PLAYING,    // プレイ中
        FINISHED    // 終了
    }
    
    /**
     * プレイヤーの状態
     */
    public enum PlayerState {
      WAITING,
      PLAYING,
      WIN,
      LOSE
    }
    
    /**
     * プレイヤー種族
     */
     public enum PlayerType {
       HOST,
       GUEST
     }
}