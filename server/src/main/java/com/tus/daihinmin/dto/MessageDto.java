package com.tus.daihinmin.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.tus.daihinmin.rules.GameRule;
import com.tus.daihinmin.rules.model.RuleSet;

import java.util.ArrayList;
import java.util.List;

/**
 * 共通メッセージDTOクラス
 */
public class MessageDto {
    
    /**
     * WELCOMEメッセージ
     */
    public static class WelcomeMessage {
        @JsonProperty("type")
        private String type = "WELCOME";
        
        @JsonProperty("playerId")
        private String playerId;
        
        @JsonProperty("resumeToken")
        private String resumeToken;
        
        @JsonProperty("message")
        private String message;
        
        public WelcomeMessage() {
        }
        
        public WelcomeMessage(String playerId, String resumeToken, String message) {
            this.playerId = playerId;
            this.resumeToken = resumeToken;
            this.message = message;
        }
        
        public String getType() { return type; }
        public void setType(String type) { this.type = type; }
        public String getPlayerId() { return playerId; }
        public void setPlayerId(String playerId) { this.playerId = playerId; }
        public String getResumeToken() { return resumeToken; }
        public void setResumeToken(String resumeToken) { this.resumeToken = resumeToken; }
        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }
    }
    
    /**
     * ROOM_CREATEDメッセージ
     */
    public static class RoomCreatedMessage {
        @JsonProperty("type")
        private String type = "ROOM_CREATED";
        
        @JsonProperty("roomId")
        private String roomId;
        
        @JsonProperty("message")
        private String message;
        
        @JsonProperty("ruleSetId")
        private String ruleSetId;
        
        @JsonProperty("ruleSetName")
        private String ruleSetName;
        
        public RoomCreatedMessage() {
        }
        
        public RoomCreatedMessage(String roomId, String message) {
            this.roomId = roomId;
            this.message = message;
        }
        
        public String getType() { return type; }
        public void setType(String type) { this.type = type; }
        public String getRoomId() { return roomId; }
        public void setRoomId(String roomId) { this.roomId = roomId; }
        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }
        public String getRuleSetId() { return ruleSetId; }
        public void setRuleSetId(String ruleSetId) { this.ruleSetId = ruleSetId; }
        public String getRuleSetName() { return ruleSetName; }
        public void setRuleSetName(String ruleSetName) { this.ruleSetName = ruleSetName; }
    }
    
    /**
     * JOINEDメッセージ
     */
    public static class JoinedMessage {
        @JsonProperty("type")
        private String type = "JOINED";
        
        @JsonProperty("roomId")
        private String roomId;
        
        @JsonProperty("message")
        private String message;
        
        @JsonProperty("players")
        private List<PlayerInfo> players;
        
        @JsonProperty("ruleSetId")
        private String ruleSetId;
        
        @JsonProperty("ruleSetName")
        private String ruleSetName;
        
        public JoinedMessage() {
            this.players = new ArrayList<>();
        }
        
        public JoinedMessage(String roomId, String message) {
            this.roomId = roomId;
            this.message = message;
            this.players = new ArrayList<>();
        }
        
        public String getType() { return type; }
        public void setType(String type) { this.type = type; }
        public String getRoomId() { return roomId; }
        public void setRoomId(String roomId) { this.roomId = roomId; }
        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }
        public List<PlayerInfo> getPlayers() { return players; }
        public void setPlayers(List<PlayerInfo> players) { this.players = players; }
        public String getRuleSetId() { return ruleSetId; }
        public void setRuleSetId(String ruleSetId) { this.ruleSetId = ruleSetId; }
        public String getRuleSetName() { return ruleSetName; }
        public void setRuleSetName(String ruleSetName) { this.ruleSetName = ruleSetName; }
        
        public static class PlayerInfo {
            @JsonProperty("playerId")
            private String playerId;
            
            @JsonProperty("playerName")
            private String playerName;
            
            @JsonProperty("seat")
            private int seat;
            
            public PlayerInfo() {
            }
            
            public PlayerInfo(String playerId, String playerName, int seat) {
                this.playerId = playerId;
                this.playerName = playerName;
                this.seat = seat;
            }
            
            public String getPlayerId() { return playerId; }
            public void setPlayerId(String playerId) { this.playerId = playerId; }
            public String getPlayerName() { return playerName; }
            public void setPlayerName(String playerName) { this.playerName = playerName; }
            public int getSeat() { return seat; }
            public void setSeat(int seat) { this.seat = seat; }
        }
    }
    
    /**
     * GAME_STARTEDメッセージ
     */
    public static class GameStartedMessage {
        @JsonProperty("type")
        private String type = "GAME_STARTED";
        
        @JsonProperty("message")
        private String message;
        
        @JsonProperty("myHand")
        private List<String> myHand;
        
        @JsonProperty("currentPlayerId")
        private String currentPlayerId;
        
        @JsonProperty("currentPlayerName")
        private String currentPlayerName;
        
        @JsonProperty("players")
        private List<PlayerInfo> players;
        
        @JsonProperty("rule")
        private GameRule rule;
        
        @JsonProperty("ruleSet")
        private RuleSet ruleSet;

        public GameStartedMessage() {
            this.myHand = new ArrayList<>();
            this.players = new ArrayList<>();
        }
        
        public String getType() { return type; }
        public void setType(String type) { this.type = type; }
        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }
        public List<String> getMyHand() { return myHand; }
        public void setMyHand(List<String> myHand) { this.myHand = myHand; }
        public String getCurrentPlayerId() { return currentPlayerId; }
        public void setCurrentPlayerId(String currentPlayerId) { this.currentPlayerId = currentPlayerId; }
        public String getCurrentPlayerName() { return currentPlayerName; }
        public void setCurrentPlayerName(String currentPlayerName) { this.currentPlayerName = currentPlayerName; }
        public List<PlayerInfo> getPlayers() { return players; }
        public void setPlayers(List<PlayerInfo> players) { this.players = players; }
        public GameRule getRule() { return rule;}
        public void setRule(GameRule rule) {this.rule = rule;}
        public RuleSet getRuleSet() { return ruleSet;}
        public void setRuleSet(RuleSet ruleSet) {this.ruleSet = ruleSet;}
        
        public static class PlayerInfo {
            @JsonProperty("playerId")
            private String playerId;
            
            @JsonProperty("playerName")
            private String playerName;
            
            @JsonProperty("seat")
            private int seat;
            
            @JsonProperty("cardCount")
            private int cardCount;
            
            public PlayerInfo() {
            }
            
            public PlayerInfo(String playerId, String playerName, int seat, int cardCount) {
                this.playerId = playerId;
                this.playerName = playerName;
                this.seat = seat;
                this.cardCount = cardCount;
            }
            
            public String getPlayerId() { return playerId; }
            public void setPlayerId(String playerId) { this.playerId = playerId; }
            public String getPlayerName() { return playerName; }
            public void setPlayerName(String playerName) { this.playerName = playerName; }
            public int getSeat() { return seat; }
            public void setSeat(int seat) { this.seat = seat; }
            public int getCardCount() { return cardCount; }
            public void setCardCount(int cardCount) { this.cardCount = cardCount; }
    }
}
    
    /**
     * ERRORメッセージ
     */
    public static class ErrorMessage {
        @JsonProperty("type")
        private String type = "ERROR";
        
        @JsonProperty("code")
        private String code;
        
        @JsonProperty("message")
        private String message;
        
        public ErrorMessage() {
        }
        
        public ErrorMessage(String code, String message) {
            this.code = code;
            this.message = message;
        }
        
        public String getType() { return type; }
        public void setType(String type) { this.type = type; }
        public String getCode() { return code; }
        public void setCode(String code) { this.code = code; }
        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }
    }
    
    /**
     * AUTO_PLAY_ENABLEDメッセージ
     */
    public static class AutoPlayEnabledMessage {
        @JsonProperty("type")
        private String type = "AUTO_PLAY_ENABLED";
        
        @JsonProperty("playerId")
        private String playerId;
        
        @JsonProperty("message")
        private String message;
        
        public AutoPlayEnabledMessage() {
        }
        
        public AutoPlayEnabledMessage(String playerId, String message) {
            this.playerId = playerId;
            this.message = message;
        }
        
        public String getType() { return type; }
        public void setType(String type) { this.type = type; }
        public String getPlayerId() { return playerId; }
        public void setPlayerId(String playerId) { this.playerId = playerId; }
        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }
    }
    
    /**
     * AUTO_PLAY_DISABLEDメッセージ
     */
    public static class AutoPlayDisabledMessage {
        @JsonProperty("type")
        private String type = "AUTO_PLAY_DISABLED";
        
        @JsonProperty("playerId")
        private String playerId;
        
        @JsonProperty("message")
        private String message;
        
        public AutoPlayDisabledMessage() {
        }
        
        public AutoPlayDisabledMessage(String playerId, String message) {
            this.playerId = playerId;
            this.message = message;
        }
        
        public String getType() { return type; }
        public void setType(String type) { this.type = type; }
        public String getPlayerId() { return playerId; }
        public void setPlayerId(String playerId) { this.playerId = playerId; }
        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }
    }
    
    /**
     * RULESET_UPDATEDメッセージ
     */
    public static class RuleSetUpdatedMessage {
        @JsonProperty("type")
        private String type = "RULESET_UPDATED";
        
        @JsonProperty("roomId")
        private String roomId;
        
        @JsonProperty("ruleSetId")
        private String ruleSetId;
        
        @JsonProperty("ruleSetName")
        private String ruleSetName;
        
        @JsonProperty("message")
        private String message;
        
        @JsonProperty("updatedBy")
        private String updatedBy;
        
        public RuleSetUpdatedMessage() {
        }
        
        public RuleSetUpdatedMessage(String roomId, String ruleSetId, String ruleSetName, String message, String updatedBy) {
            this.roomId = roomId;
            this.ruleSetId = ruleSetId;
            this.ruleSetName = ruleSetName;
            this.message = message;
            this.updatedBy = updatedBy;
        }
        
        public String getType() { return type; }
        public void setType(String type) { this.type = type; }
        public String getRoomId() { return roomId; }
        public void setRoomId(String roomId) { this.roomId = roomId; }
        public String getRuleSetId() { return ruleSetId; }
        public void setRuleSetId(String ruleSetId) { this.ruleSetId = ruleSetId; }
        public String getRuleSetName() { return ruleSetName; }
        public void setRuleSetName(String ruleSetName) { this.ruleSetName = ruleSetName; }
        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }
        public String getUpdatedBy() { return updatedBy; }
        public void setUpdatedBy(String updatedBy) { this.updatedBy = updatedBy; }
    }

    /**
     * PLAYER_LEFTメッセージ
     */
    public static class PlayerLeftMessage {
        @JsonProperty("type")
        private String type = "PLAYER_LEFT";

        @JsonProperty("roomId")
        private String roomId;

        @JsonProperty("playerId")
        private String playerId;

        @JsonProperty("message")
        private String message;

        public PlayerLeftMessage() {
        }

        public PlayerLeftMessage(String roomId, String playerId, String message) {
            this.roomId = roomId;
            this.playerId = playerId;
            this.message = message;
        }

        public String getType() { return type; }
        public void setType(String type) { this.type = type; }
        public String getRoomId() { return roomId; }
        public void setRoomId(String roomId) { this.roomId = roomId; }
        public String getPlayerId() { return playerId; }
        public void setPlayerId(String playerId) { this.playerId = playerId; }
        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }
    }
    
    /**
     * 汎用SUCCESSメッセージ
     */
    public static class SuccessMessage {
        @JsonProperty("type")
        private String type = "SUCCESS";
        
        @JsonProperty("message")
        private String message;
        
        public SuccessMessage() {
        }
        
        public SuccessMessage(String message) {
            this.message = message;
        }
        
        public String getType() { return type; }
        public void setType(String type) { this.type = type; }
        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }
    }
}
