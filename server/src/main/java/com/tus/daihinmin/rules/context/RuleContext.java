package com.tus.daihinmin.rules.context;

import com.tus.daihinmin.engine.Card;
import com.tus.daihinmin.engine.Move;
import java.util.List;
import java.util.Map;
import java.util.HashMap;

/**
 * ルール評価時のコンテキスト
 * ゲーム状態を保持し、条件評価と効果適用に必要な情報を提供
 */
public class RuleContext {
    private final String playerId;
    private final List<Card> playedCards;
    private final Move currentMove;
    private final Move lastMove;
    private final String lastPlayerId;
    private final Map<String, List<Card>> playerHands;
    private final List<String> activePlayers;
    private final int consecutivePasses;
    
    // 状態フラグ（効果によって変更される可能性がある）
    private boolean revolutionActive;
    private boolean jBackActive;
    private boolean sequenceActive;
    private boolean reverseActive;
    private boolean shouldClearField;
    private boolean shouldSkipNextPlayer;
    private int skipCount;
    
    // 動的データストレージ（ConditionからEffectへデータを渡すため）
    private final Map<String, Object> data;
    
    // ビルダーパターンで構築
    private RuleContext(Builder builder) {
        this.playerId = builder.playerId;
        this.playedCards = builder.playedCards;
        this.currentMove = builder.currentMove;
        this.lastMove = builder.lastMove;
        this.lastPlayerId = builder.lastPlayerId;
        this.playerHands = builder.playerHands;
        this.activePlayers = builder.activePlayers;
        this.consecutivePasses = builder.consecutivePasses;
        this.revolutionActive = builder.revolutionActive;
        this.jBackActive = builder.jBackActive;
        this.sequenceActive = builder.sequenceActive;
        this.reverseActive = builder.reverseActive;
        this.shouldClearField = false;
        this.shouldSkipNextPlayer = false;
        this.skipCount = 0;
        this.data = new HashMap<>();
    }
    
    // Getters
    public String getPlayerId() {
        return playerId;
    }
    
    public List<Card> getPlayedCards() {
        return playedCards;
    }
    
    public Move getCurrentMove() {
        return currentMove;
    }
    
    public Move getLastMove() {
        return lastMove;
    }
    
    public String getLastPlayerId() {
        return lastPlayerId;
    }
    
    public Map<String, List<Card>> getPlayerHands() {
        return playerHands;
    }
    
    public List<String> getActivePlayers() {
        return activePlayers;
    }
    
    public int getConsecutivePasses() {
        return consecutivePasses;
    }
    
    public boolean isRevolutionActive() {
        return revolutionActive;
    }
    
    public void setRevolutionActive(boolean revolutionActive) {
        this.revolutionActive = revolutionActive;
    }
    
    public boolean isJBackActive() {
        return jBackActive;
    }
    
    public void setJBackActive(boolean jBackActive) {
        this.jBackActive = jBackActive;
    }
    
    public boolean isSequenceActive() {
        return sequenceActive;
    }
    
    public void setSequenceActive(boolean sequenceActive) {
        this.sequenceActive = sequenceActive;
    }
    
    public boolean isReverseActive() {
        return reverseActive;
    }
    
    public void setReverseActive(boolean reverseActive) {
        this.reverseActive = reverseActive;
    }
    
    public boolean shouldClearField() {
        return shouldClearField;
    }
    
    public void setShouldClearField(boolean shouldClearField) {
        this.shouldClearField = shouldClearField;
    }
    
    public boolean shouldSkipNextPlayer() {
        return shouldSkipNextPlayer;
    }
    
    public void setShouldSkipNextPlayer(boolean shouldSkipNextPlayer) {
        this.shouldSkipNextPlayer = shouldSkipNextPlayer;
    }
    
    public int getSkipCount() {
        return skipCount;
    }
    
    public void setSkipCount(int skipCount) {
        this.skipCount = skipCount;
    }
    
    /**
     * 現在のプレイヤーの手札を取得
     */
    public List<Card> getCurrentPlayerHand() {
        return playerHands != null ? playerHands.get(playerId) : null;
    }
    
    /**
     * 動的データを設定
     * ConditionがEffectに渡したいデータを保存する
     * 
     * @param key データのキー
     * @param value データの値
     */
    public void setData(String key, Object value) {
        data.put(key, value);
    }
    
    /**
     * 動的データを取得
     * 
     * @param key データのキー
     * @return データの値（存在しない場合はnull）
     */
    public Object getData(String key) {
        return data.get(key);
    }
    
    /**
     * 動的データを型安全に取得
     * 
     * @param key データのキー
     * @param type 期待する型のクラス
     * @return データの値（存在しない場合や型が合わない場合はnull）
     */
    public <T> T getData(String key, Class<T> type) {
        Object value = data.get(key);
        if (value != null && type.isInstance(value)) {
            return type.cast(value);
        }
        return null;
    }
    
    /**
     * 動的データをInteger型で取得
     * 
     * @param key データのキー
     * @param defaultValue データが存在しない場合のデフォルト値
     * @return データの値
     */
    public int getIntData(String key, int defaultValue) {
        Integer value = getData(key, Integer.class);
        return value != null ? value : defaultValue;
    }
    
    /**
     * 動的データが存在するか確認
     * 
     * @param key データのキー
     * @return データが存在する場合true
     */
    public boolean hasData(String key) {
        return data.containsKey(key);
    }
    
    /**
     * すべての動的データをクリア
     */
    public void clearData() {
        data.clear();
    }
    
    /**
     * Builder クラス
     */
    public static class Builder {
        private String playerId;
        private List<Card> playedCards;
        private Move currentMove;
        private Move lastMove;
        private String lastPlayerId;
        private Map<String, List<Card>> playerHands;
        private List<String> activePlayers;
        private int consecutivePasses;
        private boolean revolutionActive;
        private boolean jBackActive;
        private boolean sequenceActive;
        private boolean reverseActive;
        
        public Builder playerId(String playerId) {
            this.playerId = playerId;
            return this;
        }
        
        public Builder playedCards(List<Card> playedCards) {
            this.playedCards = playedCards;
            return this;
        }
        
        public Builder currentMove(Move currentMove) {
            this.currentMove = currentMove;
            return this;
        }
        
        public Builder lastMove(Move lastMove) {
            this.lastMove = lastMove;
            return this;
        }
        
        public Builder lastPlayerId(String lastPlayerId) {
            this.lastPlayerId = lastPlayerId;
            return this;
        }
        
        public Builder playerHands(Map<String, List<Card>> playerHands) {
            this.playerHands = playerHands;
            return this;
        }
        
        public Builder activePlayers(List<String> activePlayers) {
            this.activePlayers = activePlayers;
            return this;
        }
        
        public Builder consecutivePasses(int consecutivePasses) {
            this.consecutivePasses = consecutivePasses;
            return this;
        }
        
        public Builder revolutionActive(boolean revolutionActive) {
            this.revolutionActive = revolutionActive;
            return this;
        }
        
        public Builder jBackActive(boolean jBackActive) {
            this.jBackActive = jBackActive;
            return this;
        }
        
        public Builder sequenceActive(boolean sequenceActive) {
            this.sequenceActive = sequenceActive;
            return this;
        }
        
        public Builder reverseActive(boolean reverseActive) {
            this.reverseActive = reverseActive;
            return this;
        }
        
        public RuleContext build() {
            return new RuleContext(this);
        }
    }
}