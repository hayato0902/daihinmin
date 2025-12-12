package com.tus.daihinmin.engine.ai;

import com.tus.daihinmin.engine.Card;
import com.tus.daihinmin.engine.Move;
import com.tus.daihinmin.rules.model.RuleSet;

import java.util.*;

/**
 * 軽量なゲーム状態のコンテキスト（MCTS シミュレーション用）
 * 副作用なしでコピー・変更可能
 */
public class SimulationContext {
    private final RuleSet ruleSet;
    private final Map<String, List<Card>> playerHands;
    private final List<String> playerOrder;
    private final List<String> finishedPlayers;
    private String currentPlayerId;
    private Move lastMove;
    private String lastPlayerId;
    private int consecutivePasses;
    
    // ゲーム状態フラグ
    private boolean revolutionActive;
    private boolean jBackActive;
    private boolean reverseActive;
    private boolean sequenceActive;
    
    // カードプレイ履歴
    private final List<Card> playedCardHistory;
    
    // スキップカウント
    private int skipCount;

    /**
     * コンストラクタ
     */
    public SimulationContext(
            RuleSet ruleSet,
            Map<String, List<Card>> playerHands,
            List<String> playerOrder,
            String currentPlayerId) {
        this.ruleSet = ruleSet;
        this.playerHands = new HashMap<>();
        for (Map.Entry<String, List<Card>> entry : playerHands.entrySet()) {
            this.playerHands.put(entry.getKey(), new ArrayList<>(entry.getValue()));
        }
        this.playerOrder = new ArrayList<>(playerOrder);
        this.finishedPlayers = new ArrayList<>();
        this.currentPlayerId = currentPlayerId;
        this.lastMove = null;
        this.lastPlayerId = null;
        this.consecutivePasses = 0;
        this.revolutionActive = false;
        this.jBackActive = false;
        this.reverseActive = false;
        this.sequenceActive = false;
        this.playedCardHistory = new ArrayList<>();
        this.skipCount = 0;
    }

    /**
     * プライベートコンストラクタ（deepCopy用）
     */
    private SimulationContext(SimulationContext other) {
        this.ruleSet = other.ruleSet; // RuleSetは不変として扱う
        this.playerHands = new HashMap<>();
        for (Map.Entry<String, List<Card>> entry : other.playerHands.entrySet()) {
            this.playerHands.put(entry.getKey(), new ArrayList<>(entry.getValue()));
        }
        this.playerOrder = new ArrayList<>(other.playerOrder);
        this.finishedPlayers = new ArrayList<>(other.finishedPlayers);
        this.currentPlayerId = other.currentPlayerId;
        this.lastMove = other.lastMove;
        this.lastPlayerId = other.lastPlayerId;
        this.consecutivePasses = other.consecutivePasses;
        this.revolutionActive = other.revolutionActive;
        this.jBackActive = other.jBackActive;
        this.reverseActive = other.reverseActive;
        this.sequenceActive = other.sequenceActive;
        this.playedCardHistory = new ArrayList<>(other.playedCardHistory);
        this.skipCount = other.skipCount;
    }

    /**
     * ディープコピーを作成
     */
    public SimulationContext deepCopy() {
        return new SimulationContext(this);
    }

    /**
     * ゲームが終了しているかチェック
     */
    public boolean isGameFinished() {
        // まだ手札を持っているプレイヤーが1人以下ならゲーム終了
        int playersWithCards = 0;
        for (List<Card> hand : playerHands.values()) {
            if (!hand.isEmpty()) {
                playersWithCards++;
            }
        }
        return playersWithCards <= 1;
    }

    /**
     * ランキングを取得（1位から順に）
     */
    public List<String> getRankings() {
        List<String> rankings = new ArrayList<>(finishedPlayers);
        // 残りのプレイヤーを追加
        for (String playerId : playerOrder) {
            if (!rankings.contains(playerId)) {
                rankings.add(playerId);
            }
        }
        return rankings;
    }

    /**
     * 現在のプレイヤーが上がったことを記録
     */
    public void finishCurrentPlayer() {
        if (!finishedPlayers.contains(currentPlayerId)) {
            finishedPlayers.add(currentPlayerId);
        }
    }

    /**
     * 次のプレイヤーに手番を進める
     */
    public void advanceTurn() {
        int currentIndex = playerOrder.indexOf(currentPlayerId);
        int direction = reverseActive ? -1 : 1;
        
        // 次のプレイヤーを探す（上がっていない、手札がある）
        for (int i = 1; i <= playerOrder.size(); i++) {
            int nextIndex = (currentIndex + i * direction + playerOrder.size()) % playerOrder.size();
            String nextPlayerId = playerOrder.get(nextIndex);
            
            if (!finishedPlayers.contains(nextPlayerId) && !playerHands.get(nextPlayerId).isEmpty()) {
                currentPlayerId = nextPlayerId;
                return;
            }
        }
    }

    /**
     * 場をクリア（全員パスなど）
     */
    public void clearField() {
        lastMove = null;
        lastPlayerId = null;
        consecutivePasses = 0;
        reverseActive = false;
        sequenceActive = false;
    }

    /**
     * パスをカウント
     */
    public void incrementPass() {
        consecutivePasses++;
    }

    /**
     * パスカウントをリセット
     */
    public void resetPassCount() {
        consecutivePasses = 0;
    }

    // Getters and Setters
    public RuleSet getRuleSet() {
        return ruleSet;
    }

    public Map<String, List<Card>> getPlayerHands() {
        return playerHands;
    }

    public List<String> getPlayerOrder() {
        return playerOrder;
    }

    public List<String> getFinishedPlayers() {
        return finishedPlayers;
    }

    public String getCurrentPlayerId() {
        return currentPlayerId;
    }

    public void setCurrentPlayerId(String playerId) {
        this.currentPlayerId = playerId;
    }

    public Move getLastMove() {
        return lastMove;
    }

    public void setLastMove(Move move) {
        this.lastMove = move;
    }

    public String getLastPlayerId() {
        return lastPlayerId;
    }

    public void setLastPlayerId(String playerId) {
        this.lastPlayerId = playerId;
    }

    public int getConsecutivePasses() {
        return consecutivePasses;
    }

    public boolean isRevolutionActive() {
        return revolutionActive;
    }

    public void setRevolutionActive(boolean active) {
        this.revolutionActive = active;
    }

    public boolean isJBackActive() {
        return jBackActive;
    }

    public void setJBackActive(boolean active) {
        this.jBackActive = active;
    }

    public boolean isReverseActive() {
        return reverseActive;
    }

    public void setReverseActive(boolean active) {
        this.reverseActive = active;
    }

    public boolean isSequenceActive() {
        return sequenceActive;
    }

    public void setSequenceActive(boolean active) {
        this.sequenceActive = active;
    }

    public List<Card> getPlayedCardHistory() {
        return playedCardHistory;
    }

    public void addPlayedCards(List<Card> cards) {
        playedCardHistory.addAll(cards);
    }

    public int getSkipCount() {
        return skipCount;
    }

    public void setSkipCount(int count) {
        this.skipCount = count;
    }

    public List<String> getActivePlayers() {
        List<String> active = new ArrayList<>();
        for (String playerId : playerOrder) {
            if (!finishedPlayers.contains(playerId) && !playerHands.get(playerId).isEmpty()) {
                active.add(playerId);
            }
        }
        return active;
    }
}