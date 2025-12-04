package com.tus.daihinmin.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.tus.daihinmin.rules.GameRule;

import java.util.List;
import java.util.ArrayList;

/**
 * ゲーム状態をクライアントに送信するためのDTO
 */
public class GameStateMessage {
    
    @JsonProperty("type")
    private String type = "GAME_STATE";
    
    @JsonProperty("timestamp")
    private long timestamp;
    
    @JsonProperty("myHand")
    private List<String> myHand;
    
    @JsonProperty("field")
    private FieldInfo field;

    @JsonProperty("fieldHistory")
    private List<String> fieldHistory;
    
    @JsonProperty("gameStatus")
    private GameStatus gameStatus;
    
    @JsonProperty("players")
    private List<PlayerInfo> players;
    
    @JsonProperty("events")
    private List<GameEvent> events;
    
    @JsonProperty("gameFinished")
    private boolean gameFinished;
    
    @JsonProperty("finalRankings")
    private List<RankingInfo> finalRankings;

    @JsonProperty("rule")
    private GameRule rule;

    @JsonProperty("sevenPass")
    private SevenPassInfo sevenPass;
    
    public GameStateMessage() {
        this.timestamp = System.currentTimeMillis();
        this.myHand = new ArrayList<>();
        this.players = new ArrayList<>();
        this.events = new ArrayList<>();
        this.finalRankings = new ArrayList<>();
        this.gameStatus = new GameStatus();
        this.fieldHistory = new ArrayList<>();
    }
    
    // Getters and Setters
    
    public String getType() {
        return type;
    }
    
    public void setType(String type) {
        this.type = type;
    }
    
    public long getTimestamp() {
        return timestamp;
    }
    
    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }
    
    public List<String> getMyHand() {
        return myHand;
    }
    
    public void setMyHand(List<String> myHand) {
        this.myHand = myHand;
    }
    
    public FieldInfo getField() {
        return field;
    }
    
    public void setField(FieldInfo field) {
        this.field = field;
    }

    public List<String> getFieldHistory() {
        return fieldHistory;
    }

    public void setFieldHistory(List<String> fieldHistory) {
        this.fieldHistory = fieldHistory;
    }
    
    public GameStatus getGameStatus() {
        return gameStatus;
    }
    
    public void setGameStatus(GameStatus gameStatus) {
        this.gameStatus = gameStatus;
    }
    
    public List<PlayerInfo> getPlayers() {
        return players;
    }
    
    public void setPlayers(List<PlayerInfo> players) {
        this.players = players;
    }
    
    public List<GameEvent> getEvents() {
        return events;
    }
    
    public void setEvents(List<GameEvent> events) {
        this.events = events;
    }
    
    public boolean isGameFinished() {
        return gameFinished;
    }
    
    public void setGameFinished(boolean gameFinished) {
        this.gameFinished = gameFinished;
    }
    
    public List<RankingInfo> getFinalRankings() {
        return finalRankings;
    }
    
    public void setFinalRankings(List<RankingInfo> finalRankings) {
        this.finalRankings = finalRankings;
    }

    public GameRule getRule() {
        return rule;
    }

    public void setRule(GameRule rule) {
        this.rule = rule;
    }

    public SevenPassInfo getSevenPass() {
        return sevenPass;
    }

    public void setSevenPass(SevenPassInfo sevenPass) {
        this.sevenPass = sevenPass;
    }
    
    // Inner Classes
    
    /**
     * 場の情報
     */
    public static class FieldInfo {
        @JsonProperty("cards")
        private List<String> cards;
        
        @JsonProperty("playerId")
        private String playerId;
        
        @JsonProperty("playerName")
        private String playerName;
        
        public FieldInfo() {
            this.cards = new ArrayList<>();
        }
        
        public FieldInfo(List<String> cards, String playerId, String playerName) {
            this.cards = cards;
            this.playerId = playerId;
            this.playerName = playerName;
        }
        
        public List<String> getCards() {
            return cards;
        }
        
        public void setCards(List<String> cards) {
            this.cards = cards;
        }
        
        public String getPlayerId() {
            return playerId;
        }
        
        public void setPlayerId(String playerId) {
            this.playerId = playerId;
        }
        
        public String getPlayerName() {
            return playerName;
        }
        
        public void setPlayerName(String playerName) {
            this.playerName = playerName;
        }
    }
    
    /**
     * ゲームステータス（特殊ルール状態）
     */
    public static class GameStatus {
        @JsonProperty("revolution")
        private boolean revolution;
        
        @JsonProperty("jback")
        private boolean jback;

        @JsonProperty("reverse")
        private boolean reverse;
        
        @JsonProperty("sequence")
        private boolean sequence;
        
        public GameStatus() {
            this.revolution = false;
            this.jback = false;
            this.reverse = false;
            this.sequence = false;
        }
        
        public GameStatus(boolean revolution, boolean jback, boolean reverse, boolean sequence) {
            this.revolution = revolution;
            this.jback = jback;
            this.reverse = reverse;
            this.sequence = sequence;
        }
        
        public boolean isRevolution() {
            return revolution;
        }
        
        public void setRevolution(boolean revolution) {
            this.revolution = revolution;
        }
        
        public boolean isJback() {
            return jback;
        }
        
        public void setJback(boolean jback) {
            this.jback = jback;
        }

        public boolean isReverse() {
            return reverse;
        }

        public void setReverse(boolean reverse) {
            this.reverse = reverse;
        }
        
        public boolean isSequence() {
            return sequence;
        }
        
        public void setSequence(boolean sequence) {
            this.sequence = sequence;
        }
    }
    
    /**
     * プレイヤー情報
     */
    public static class PlayerInfo {
        @JsonProperty("id")
        private String id;
        
        @JsonProperty("name")
        private String name;
        
        @JsonProperty("seat")
        private int seat;
        
        @JsonProperty("cardCount")
        private int cardCount;
        
        @JsonProperty("isCurrentTurn")
        private boolean isCurrentTurn;
        
        @JsonProperty("lastAction")
        private String lastAction; // PLAYED, PASSED, WAITING, FINISHED
        
        @JsonProperty("lastActionDetail")
        private ActionDetail lastActionDetail;
        
        @JsonProperty("isFinished")
        private boolean isFinished;
        
        @JsonProperty("rank")
        private Integer rank;
        
        @JsonProperty("rankTitle")
        private String rankTitle;
        
        @JsonProperty("isCpu")
        private boolean isCpu;
        
        public PlayerInfo() {
        }
        
        // Getters and Setters
        
        public String getId() {
            return id;
        }
        
        public void setId(String id) {
            this.id = id;
        }
        
        public String getName() {
            return name;
        }
        
        public void setName(String name) {
            this.name = name;
        }
        
        public int getSeat() {
            return seat;
        }
        
        public void setSeat(int seat) {
            this.seat = seat;
        }
        
        public int getCardCount() {
            return cardCount;
        }
        
        public void setCardCount(int cardCount) {
            this.cardCount = cardCount;
        }
        
        public boolean isCurrentTurn() {
            return isCurrentTurn;
        }
        
        public void setCurrentTurn(boolean currentTurn) {
            isCurrentTurn = currentTurn;
        }
        
        public String getLastAction() {
            return lastAction;
        }
        
        public void setLastAction(String lastAction) {
            this.lastAction = lastAction;
        }
        
        public ActionDetail getLastActionDetail() {
            return lastActionDetail;
        }
        
        public void setLastActionDetail(ActionDetail lastActionDetail) {
            this.lastActionDetail = lastActionDetail;
        }
        
        public boolean isFinished() {
            return isFinished;
        }
        
        public void setFinished(boolean finished) {
            isFinished = finished;
        }
        
        public Integer getRank() {
            return rank;
        }
        
        public void setRank(Integer rank) {
            this.rank = rank;
        }
        
        public String getRankTitle() {
            return rankTitle;
        }
        
        public void setRankTitle(String rankTitle) {
            this.rankTitle = rankTitle;
        }
        
        public boolean isCpu() {
            return isCpu;
        }
        
        public void setCpu(boolean cpu) {
            isCpu = cpu;
        }
    }
    
    /**
     * 行動の詳細情報
     */
    public static class ActionDetail {
        @JsonProperty("cardCount")
        private Integer cardCount;
        
        @JsonProperty("timestamp")
        private long timestamp;
        
        public ActionDetail() {
            this.timestamp = System.currentTimeMillis();
        }
        
        public ActionDetail(Integer cardCount) {
            this.cardCount = cardCount;
            this.timestamp = System.currentTimeMillis();
        }
        
        public Integer getCardCount() {
            return cardCount;
        }
        
        public void setCardCount(Integer cardCount) {
            this.cardCount = cardCount;
        }
        
        public long getTimestamp() {
            return timestamp;
        }
        
        public void setTimestamp(long timestamp) {
            this.timestamp = timestamp;
        }
    }
    
    /**
     * ゲームイベント
     */
    public static class GameEvent {
        @JsonProperty("type")
        private String type;
        
        @JsonProperty("message")
        private String message;
        
        @JsonProperty("playerId")
        private String playerId;
        
        public GameEvent() {
        }
        
        public GameEvent(String type, String message, String playerId) {
            this.type = type;
            this.message = message;
            this.playerId = playerId;
        }
        
        public String getType() {
            return type;
        }
        
        public void setType(String type) {
            this.type = type;
        }
        
        public String getMessage() {
            return message;
        }
        
        public void setMessage(String message) {
            this.message = message;
        }
        
        public String getPlayerId() {
            return playerId;
        }
        
        public void setPlayerId(String playerId) {
            this.playerId = playerId;
        }
    }
    
    /**
     * ランキング情報
     */
    public static class RankingInfo {
        @JsonProperty("playerId")
        private String playerId;
        
        @JsonProperty("playerName")
        private String playerName;
        
        @JsonProperty("rank")
        private int rank;
        
        @JsonProperty("rankTitle")
        private String rankTitle;
        
        public RankingInfo() {
        }
        
        public RankingInfo(String playerId, String playerName, int rank, String rankTitle) {
            this.playerId = playerId;
            this.playerName = playerName;
            this.rank = rank;
            this.rankTitle = rankTitle;
        }
        
        public String getPlayerId() {
            return playerId;
        }
        
        public void setPlayerId(String playerId) {
            this.playerId = playerId;
        }
        
        public String getPlayerName() {
            return playerName;
        }
        
        public void setPlayerName(String playerName) {
            this.playerName = playerName;
        }
        
        public int getRank() {
            return rank;
        }
        
        public void setRank(int rank) {
            this.rank = rank;
        }
        
        public String getRankTitle() {
            return rankTitle;
        }
        
        public void setRankTitle(String rankTitle) {
            this.rankTitle = rankTitle;
        }
    }

    public static class SevenPassInfo {
        @JsonProperty("pending")
        private boolean pending;

        @JsonProperty("giverId")
        private String giverId;

        @JsonProperty("giverName")
        private String giverName;

        @JsonProperty("targetId")
        private String targetId;

        @JsonProperty("targetName")
        private String targetName;

        @JsonProperty("requiredCards")
        private int requiredCards;

        @JsonProperty("canSelect")
        private boolean canSelect;

        @JsonProperty("selectableCards")
        private List<String> selectableCards = new ArrayList<>();

        public boolean isPending() {
            return pending;
        }

        public void setPending(boolean pending) {
            this.pending = pending;
        }

        public String getGiverId() {
            return giverId;
        }

        public void setGiverId(String giverId) {
            this.giverId = giverId;
        }

        public String getGiverName() {
            return giverName;
        }

        public void setGiverName(String giverName) {
            this.giverName = giverName;
        }

        public String getTargetId() {
            return targetId;
        }

        public void setTargetId(String targetId) {
            this.targetId = targetId;
        }

        public String getTargetName() {
            return targetName;
        }

        public void setTargetName(String targetName) {
            this.targetName = targetName;
        }

        public int getRequiredCards() {
            return requiredCards;
        }

        public void setRequiredCards(int requiredCards) {
            this.requiredCards = requiredCards;
        }

        public boolean isCanSelect() {
            return canSelect;
        }

        public void setCanSelect(boolean canSelect) {
            this.canSelect = canSelect;
        }

        public List<String> getSelectableCards() {
            return selectableCards;
        }

        public void setSelectableCards(List<String> selectableCards) {
            this.selectableCards = selectableCards != null ? selectableCards : new ArrayList<>();
        }
    }
}
