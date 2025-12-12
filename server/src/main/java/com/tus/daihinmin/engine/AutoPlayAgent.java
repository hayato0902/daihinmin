package com.tus.daihinmin.engine;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.tus.daihinmin.engine.ai.MCTSAgent;
import com.tus.daihinmin.rules.RuleEngine;

/**
 * 自動プレイエージェント
 * 指定されたプレイヤーを自動的にプレイする
 */
@Component
public class AutoPlayAgent {
    
    public enum AIType {
        RANDOM,  // ランダムAI（最弱の手を出す）
        MCTS     // MCTS AI（モンテカルロ木探索）
    }
    
    private static final Logger logger = LoggerFactory.getLogger(AutoPlayAgent.class);
    
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
    private final ConcurrentHashMap<String, Boolean> autoPlayers = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, AIType> playerAITypes = new ConcurrentHashMap<>();
    
    private GameEngine gameEngine;
    private RoomManager roomManager;
    private RuleEngine ruleEngine;
    private AutoPlayCallback callback;
    private MCTSAgent mctsAgent;
    
    public interface AutoPlayCallback {
        void onAutoPlay(String playerId, String move, String roomId);
        void onAutoPass(String playerId, String roomId);
        void onAutoSevenPass(String playerId, String roomId);
    }
    
    public void setGameEngine(GameEngine gameEngine) {
        this.gameEngine = gameEngine;
    }
    
    public void setRoomManager(RoomManager roomManager) {
        this.roomManager = roomManager;
    }
    
    public void setRuleEngine(RuleEngine ruleEngine) {
        this.ruleEngine = ruleEngine;
        // RuleEngineが設定されたらMCTS AIを初期化
        if (ruleEngine != null) {
            this.mctsAgent = new MCTSAgent(ruleEngine);
        }
    }
    
    public void setCallback(AutoPlayCallback callback) {
        this.callback = callback;
    }
    
    /**
     * プレイヤーを自動プレイモードに設定（デフォルトはランダムAI）
     */
    public void enableAutoPlay(String playerId) {
        enableAutoPlay(playerId, AIType.RANDOM);
    }
    
    /**
     * プレイヤーを指定したAIタイプで自動プレイモードに設定
     */
    public void enableAutoPlay(String playerId, AIType aiType) {
        autoPlayers.put(playerId, true);
        playerAITypes.put(playerId, aiType);
        logger.info("Auto play enabled for player: {} with AI type: {}", playerId, aiType);
    }
    
    /**
     * プレイヤーの自動プレイモードを無効化
     */
    public void disableAutoPlay(String playerId) {
        autoPlayers.remove(playerId);
        playerAITypes.remove(playerId);
        logger.info("Auto play disabled for player: {}", playerId);
    }
    
    /**
     * プレイヤーが自動プレイモードかチェック
     */
    public boolean isAutoPlay(String playerId) {
        return autoPlayers.getOrDefault(playerId, false);
    }
    
    /**
     * プレイヤーのAIタイプを取得
     */
    public AIType getAIType(String playerId) {
        return playerAITypes.getOrDefault(playerId, AIType.RANDOM);
    }
    
    /**
     * 現在のプレイヤーが自動プレイ対象の場合、1秒後に行動する
     */
    public void checkAndScheduleAutoPlay(String roomId, String currentPlayerId, GameEngine.GameContext gameContext) {
        if (!isAutoPlay(currentPlayerId)) {
            return;
        }

        // 7渡しのカード選択が必要であれば通常の自動プレイ処理に入る前に解決する
        if (handlePendingSevenPass(roomId, currentPlayerId, gameContext)) {
            return;
        }
        
        // 手札が0枚のプレイヤーはスキップ
        List<Card> playerHand = gameContext.getPlayerHands().get(currentPlayerId);
        if (playerHand == null || playerHand.isEmpty()) {
            logger.info("プレイヤー {} の手札が0枚のため、自動プレイをスキップ", currentPlayerId);
            return;
        }
        
        scheduler.schedule(() -> {
            try {
                executeAutoPlay(roomId, currentPlayerId, gameContext);
            } catch (Exception e) {
                logger.error("Error during auto play for player {}: {}", currentPlayerId, e.getMessage(), e);
            }
        }, 1, TimeUnit.SECONDS);
    }
    
    /**
     * 自動プレイを実行
     */
    private void executeAutoPlay(String roomId, String playerId, GameEngine.GameContext gameContext) {
        if (handlePendingSevenPass(roomId, playerId, gameContext)) {
            return;
        }
        
        // AIタイプに応じて最適な手を見つける
        AIType aiType = getAIType(playerId);
        String move = findBestMove(gameContext, playerId, aiType);
        
        if (move != null) {
            logger.info("Auto player {} ({}) plays: {}", playerId, aiType, move);
            if (callback != null) {
                callback.onAutoPlay(playerId, move, roomId);
            }
        } else {
            logger.info("Auto player {} ({}) passes", playerId, aiType);
            if (callback != null) {
                callback.onAutoPass(playerId, roomId);
            }
        }
    }
    
    /**
     * ゲーム状態を元に最適な手を見つける（デフォルトはランダムAI）
     */
    public String findBestMove(GameEngine.GameContext gameContext, String playerId) {
        return findBestMove(gameContext, playerId, AIType.RANDOM);
    }
    
    /**
     * 指定されたAIタイプで最適な手を見つける
     */
    public String findBestMove(GameEngine.GameContext gameContext, String playerId, AIType aiType) {
        if (aiType == AIType.MCTS && mctsAgent != null) {
            return findBestMoveMCTS(gameContext, playerId);
        } else {
            return findBestMoveRandom(gameContext, playerId);
        }
    }
    
    /**
     * MCTS AIを使って最適な手を見つける
     */
    private String findBestMoveMCTS(GameEngine.GameContext gameContext, String playerId) {
        if (mctsAgent == null) {
            logger.warn("MCTS agent not initialized, falling back to random AI");
            return findBestMoveRandom(gameContext, playerId);
        }
        
        try {
            String move = mctsAgent.findBestMove(gameContext, playerId);
            return move;
        } catch (Exception e) {
            logger.error("Error in MCTS AI for player {}: {}", playerId, e.getMessage(), e);
            // MCTSでエラーが発生した場合はランダムAIにフォールバック
            return findBestMoveRandom(gameContext, playerId);
        }
    }
    
    /**
     * ランダムAI（最弱のカードを出す）を使って手を見つける
     */
    private String findBestMoveRandom(GameEngine.GameContext gameContext, String playerId) {
        List<Card> playerHand = gameContext.getPlayerHands().get(playerId);
        if (playerHand == null || playerHand.isEmpty()) {
            return null;
        }
        
        Move lastMove = gameContext.getLastMove();
        
        // 場に何も出ていない場合、最弱の単体カードを出す
        if (lastMove == null) {
            Card weakestCard = findWeakestCard(playerHand, gameContext.isRevolutionActive(), gameContext.isJBackActive());
            if (weakestCard != null) {
                return "SINGLE:" + weakestCard.toString();
            }
            return null;
        }
        
        // 場にカードが出ている場合、出せる最弱の手を探す
        return findWeakestValidMove(playerHand, lastMove, gameContext);
    }
    
    /**
     * 最弱のカードを見つける
     */
    private Card findWeakestCard(List<Card> hand, boolean revolutionActive, boolean jBackActive) {
        if (hand.isEmpty()) return null;
        
        // Jバック効果を考慮した実際の革命状態
        boolean effectiveRevolution = jBackActive ? !revolutionActive : revolutionActive;
        
        return hand.stream()
                .min(Comparator.comparingInt(card -> {
                    int value = card.getRank().getValue();
                    // 革命中は小さい値が強いので、弱いカードは大きい値
                    return effectiveRevolution ? -value : value;
                }))
                .orElse(null);
    }


    /**
     * 出せる最弱の手を見つける
     */
    private String findWeakestValidMove(List<Card> hand, Move lastMove, GameEngine.GameContext gameContext) {
        Move.Type lastType = lastMove.getType();
        int lastCardCount = lastMove.getCards().size();
        
        List<Move> validMoves = new ArrayList<>();
        
        // Jバック効果を考慮した実際の革命状態
        boolean revolutionActive = gameContext.isRevolutionActive();
        boolean jBackActive = gameContext.isJBackActive();
        boolean effectiveRevolution = jBackActive ? !revolutionActive : revolutionActive;
        
        // 同じタイプ・同じ枚数の手を生成して検証
        switch (lastType) {
            case SINGLE:
                for (Card card : hand) {
                    String moveStr = "SINGLE:" + card.toString();
                    if (gameEngine.isLegalMove(moveStr, gameContext)) {
                        try {
                            validMoves.add(Move.fromString(moveStr));
                        } catch (Exception e) {
                            logger.warn("Failed to parse move: {}", moveStr);
                        }
                    }
                }
                break;
                
            case PAIR:
                // ペアを探す
                for (int i = 0; i < hand.size(); i++) {
                    for (int j = i + 1; j < hand.size(); j++) {
                        Card card1 = hand.get(i);
                        Card card2 = hand.get(j);
                        if (card1.getRank() == card2.getRank()) {
                            String moveStr = "PAIR:" + card1.toString() + "," + card2.toString();
                            if (gameEngine.isLegalMove(moveStr, gameContext)) {
                                try {
                                    validMoves.add(Move.fromString(moveStr));
                                } catch (Exception e) {
                                    logger.warn("Failed to parse move: {}", moveStr);
                                }
                            }
                        }
                    }
                }
                break;
                
            case TRIPLE:
                // トリプルを探す
                for (int i = 0; i < hand.size(); i++) {
                    for (int j = i + 1; j < hand.size(); j++) {
                        for (int k = j + 1; k < hand.size(); k++) {
                            Card card1 = hand.get(i);
                            Card card2 = hand.get(j);
                            Card card3 = hand.get(k);
                            if (card1.getRank() == card2.getRank() && card2.getRank() == card3.getRank()) {
                                String moveStr = "TRIPLE:" + card1.toString() + "," + card2.toString() + "," + card3.toString();
                                if (gameEngine.isLegalMove(moveStr, gameContext)) {
                                    try {
                                        validMoves.add(Move.fromString(moveStr));
                                    } catch (Exception e) {
                                        logger.warn("Failed to parse move: {}", moveStr);
                                    }
                                }
                            }
                        }
                    }
                }
                break;
                
            case QUADRUPLE:
                // 4枚組を探す
                for (int i = 0; i < hand.size(); i++) {
                    for (int j = i + 1; j < hand.size(); j++) {
                        for (int k = j + 1; k < hand.size(); k++) {
                            for (int l = k + 1; l < hand.size(); l++) {
                                Card card1 = hand.get(i);
                                Card card2 = hand.get(j);
                                Card card3 = hand.get(k);
                                Card card4 = hand.get(l);
                                if (card1.getRank() == card2.getRank() && 
                                    card2.getRank() == card3.getRank() && 
                                    card3.getRank() == card4.getRank()) {
                                    String moveStr = "QUADRUPLE:" + card1.toString() + "," + card2.toString() + "," + card3.toString() + "," + card4.toString();
                                    if (gameEngine.isLegalMove(moveStr, gameContext)) {
                                        try {
                                            validMoves.add(Move.fromString(moveStr));
                                        } catch (Exception e) {
                                            logger.warn("Failed to parse move: {}", moveStr);
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                break;
                
            case SEQUENCE:
                // 階段を探す（簡略化：3枚以上の連続したカード）
                // 実装は複雑になるため、基本的なケースのみ対応
                break;
        }
        
        // 最弱の手を選択
        if (validMoves.isEmpty()) {
            return null;
        }
        
        // 有効な革命状態を使用して最弱の手を見つける
        Move weakestMove = validMoves.stream()
                .min((m1, m2) -> {
                    // 各手の最小ランクを比較
                    int rank1 = m1.getCards().stream()
                            .mapToInt(c -> c.getRank().getValue())
                            .min()
                            .orElse(0);
                    int rank2 = m2.getCards().stream()
                            .mapToInt(c -> c.getRank().getValue())
                            .min()
                            .orElse(0);
                    
                    // 革命中は値が大きいほど弱い
                    if (effectiveRevolution) {
                        return Integer.compare(rank2, rank1); // 逆順
                    } else {
                        return Integer.compare(rank1, rank2); // 通常
                    }
                })
                .orElse(null);
        
        return weakestMove != null ? weakestMove.toString() : null;
    }
    
    /**
     * 7渡し選択待ちであればUI操作を待たずに自動選択を実行する
     */
    private boolean handlePendingSevenPass(String roomId, String playerId, GameEngine.GameContext gameContext) {
        if (gameContext == null || !gameContext.isAwaitingSevenPassSelection()) {
            return false;
        }
        GameEngine.GameContext.PendingSevenPass pending = gameContext.getPendingSevenPass();
        if (pending == null || !playerId.equals(pending.getGiverId())) {
            return false;
        }
        logger.info("Auto player {} は7渡し選択待ちのため自動選択を実行します", playerId);
        if (callback != null) {
            callback.onAutoSevenPass(playerId, roomId);
        }
        return true;
    }
    
    /**
     * シャットダウン時にスケジューラを停止
     */
    public void shutdown() {
        scheduler.shutdown();
        try {
            if (!scheduler.awaitTermination(5, TimeUnit.SECONDS)) {
                scheduler.shutdownNow();
            }
        } catch (InterruptedException e) {
            scheduler.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
}
