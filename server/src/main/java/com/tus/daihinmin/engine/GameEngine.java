package com.tus.daihinmin.engine;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * ゲームエンジン
 * 手番進行と合法手の処理を担当
 */
@Component
public class GameEngine {
    
    private static final Logger logger = LoggerFactory.getLogger(GameEngine.class);
    
    /**
     * ゲームを初期化（手札分配など）
     */
    public GameContext initializeGame(String roomId, int seats, List<String> playerIds) {
        GameContext context = new GameContext(roomId);
        
        // デッキを作成してシャッフル
        List<Card> deck = createDeck();
        Collections.shuffle(deck);
        
        
        
        // 手札を分配（各プレイヤー13枚ずつ）
        Map<String, List<Card>> hands = new HashMap<>();
        int cardsPerPlayer = 52 / seats;
        int dealedCards = 0;
        
        for (int i = 0; i < playerIds.size(); i++) {
            String playerId = playerIds.get(i);
            List<Card> hand = new ArrayList<>();
            
            for (int j = 0; j < cardsPerPlayer; j++) {
                hand.add(deck.get(i * cardsPerPlayer + j));
                dealedCards++;
            }
            
            // 手札をソート（強い順）
            Collections.sort(hand, (a, b) -> 
                Integer.compare(b.getRank().getValue(), a.getRank().getValue()));
            
            hands.put(playerId, hand);
        }
        
        for (int i = 0; dealedCards < 52; i++) {
          String playerId = playerIds.get(i % seats);
          List<Card> hand = hands.get(playerId);
          
          hand.add(deck.get(dealedCards));
          dealedCards++;
          
          // 手札をソート（強い順）
          Collections.sort(hand, (a, b) -> 
              Integer.compare(b.getRank().getValue(), a.getRank().getValue()));
          
        }
        
        context.setPlayerHands(hands);
        context.setPlayerOrder(new ArrayList<>(playerIds));
        
        // ダイヤの3を持っているプレイヤーから開始
        String firstPlayer = findPlayerWithCard(hands, new Card(Card.Suit.DIAMONDS, Card.Rank.THREE));
        context.setCurrentPlayerId(firstPlayer != null ? firstPlayer : playerIds.get(0));
        
        return context;
    }
    
    /**
     * 手の合法性をチェック
     */
    public boolean isLegalMove(String moveStr, GameContext context) {
        try {
            Move move = Move.fromString(moveStr);
            
            // 手が有効な形かチェック
            if (!move.isValid()) {
                return false;
            }
            
            // プレイヤーが該当のカードを持っているかチェック
            String currentPlayer = context.getCurrentPlayerId();
            List<Card> playerHand = context.getPlayerHands().get(currentPlayer);
            if (!playerHand.containsAll(move.getCards())) {
                return false;
            }
            
            // 場に出ている手より強いかチェック
            Move lastMove = context.getLastMove();
            if (lastMove != null) {
                return move.isStrongerThan(lastMove, context.isRevolutionActive(), context.isJBackActive());
            }
            
            return true;
        } catch (Exception e) {
            return false;
        }
    }
    
    /**
     * 手を適用
     */
    public GameResult applyMove(String playerId, String moveStr, GameContext context) {
        if (!playerId.equals(context.getCurrentPlayerId())) {
            return new GameResult(false, "It's not your turn");
        }
        
        if (!isLegalMove(moveStr, context)) {
            return new GameResult(false, "Illegal move");
        }
        
        try {
            Move move = Move.fromString(moveStr);
            
            logger.info("プレイヤー {} がカード {} を出そうとしています", playerId, move.getCards());
            
            // プレイヤーの手札からカードを削除
            List<Card> playerHand = context.getPlayerHands().get(playerId);
            playerHand.removeAll(move.getCards());
            
            logger.info("プレイヤー {} の手札削除後の残り枚数: {}", playerId, playerHand.size());
            
            // 場の状態を更新
            context.setLastMove(move);
            context.setLastPlayerId(playerId);
            
            // カードが出されたので連続パス数をリセット
            context.resetPassCount();
            
            // プレイヤーの行動を記録
            context.setPlayerLastAction(playerId, moveStr);
            
            // 革命チェック
            boolean revolutionTriggered = false;
            if (move.isRevolution()) {
                context.setRevolutionActive(!context.isRevolutionActive());
                revolutionTriggered = true;
            }
            
            // 階段（シーケンス）チェック
            if (move.getType() == Move.Type.SEQUENCE) {
                context.setSequenceActive(true);
            } else {
                context.setSequenceActive(false);
            }
            
            // Jバックチェック（Jが含まれる場合）
            boolean jBackTriggered = false;
            boolean hasJack = move.getCards().stream().anyMatch(card -> 
                card.getRank() == Card.Rank.JACK);
            logger.info("Jバックチェック: カードにJが含まれる={}, 現在のJバック状態={}", hasJack, context.isJBackActive());
            if (hasJack) {
                boolean oldState = context.isJBackActive();
                context.setJBackActive(!context.isJBackActive());
                jBackTriggered = true;
                logger.info("Jバック効果が発動: 旧状態={}, 新しい状態={}", oldState, context.isJBackActive());
            }
            
            // 8切りチェック（8が含まれる場合）
            boolean eightCutTriggered = false;
            boolean hasEight = move.getCards().stream().anyMatch(card -> 
                card.getRank() == Card.Rank.EIGHT);
            if (hasEight) {
                eightCutTriggered = true;
            }
            // ===== [7渡し] ここから追記（GameEngine.java / applyMove 内） =====

            // --- 7渡し（7が含まれていれば強制発動） ---
            boolean sevenPassTriggered = false;
            int sevenPassCount = 0;

            int sevens = move.countSevens(); // ← Move に追加したユーティリティ
            if (sevens > 0) {
                // 次の有効プレイヤーを特定
                String targetPlayerId = findNextActivePlayer(context);

                // 現在プレイヤーの残り手札（※すでに今回出したカードは remove 済み）
                List<Card> curHand = context.getPlayerHands().get(playerId);

                if (targetPlayerId != null && curHand != null && !curHand.isEmpty()) {
                    // 渡せる枚数を決定（手札が足りなければ足りる分だけ）
                    int give = Math.min(sevens, curHand.size());
                    if (give > 0) {
                        // 弱いカードから give 枚選ぶ（Rank.getValue() 昇順）
                        List<Card> sorted = new ArrayList<>(curHand);
                        Collections.sort(sorted, (a, b) ->
                                Integer.compare(a.getRank().getValue(), b.getRank().getValue()));
                        List<Card> toTransfer = new ArrayList<>(sorted.subList(0, give));

                        // 手札から除去 → 相手手札へ追加
                        curHand.removeAll(toTransfer);
                        List<Card> tgtHand = context.getPlayerHands().get(targetPlayerId);
                        if (tgtHand == null) {
                            tgtHand = new ArrayList<>();
                            context.getPlayerHands().put(targetPlayerId, tgtHand);
                        }
                        tgtHand.addAll(toTransfer);

                        // 相手手札は強い順ソートに揃えておく（初期配布時の並びに合わせる）
                        Collections.sort(tgtHand, (a, b) ->
                                Integer.compare(b.getRank().getValue(), a.getRank().getValue()));

                        sevenPassTriggered = true;
                        sevenPassCount = give;

                        logger.info("7渡し: {} -> {} に {} 枚転送。cards={}",
                                playerId, targetPlayerId, give, toTransfer);
                    }
                }
            }

// ===== [7渡し] ここまで追記（GameEngine.java / applyMove 内） =====

            
            // 手札が0枚になったかチェック
            boolean playerFinished = false;
            boolean gameFinished = false;
            Integer playerRank = null;
            logger.info("手札チェック: プレイヤー {} の手札サイズ = {}", playerId, playerHand.size());
            if (playerHand.isEmpty()) {
                playerRank = context.getNextRank();
                context.setPlayerRanking(playerId, playerRank);
                context.addFinishedPlayer(playerId);
                playerFinished = true;
                logger.info("プレイヤー {} が {}位で終了", playerId, playerRank);
                
                // 3人が終了したらゲーム終了
                if (context.getFinishedPlayers().size() >= 3) {
                    context.setGameFinished(true);
                    gameFinished = true;
                    logger.info("ゲーム終了: 3人が終了");
                }
            }
            
            if (hasEight) {
                // 8切り：場を流して同じプレイヤーが続行
                context.clearField();
                // 現在のプレイヤーはそのまま
                String message = "8-cut! Field cleared, same player continues";
                if (playerFinished) {
                    if (gameFinished) {
                        message = String.format("Player finished! Rank: %d. Game finished! 8-cut activated.", playerRank);
                    } else {
                        message = String.format("Player finished! Rank: %d. 8-cut activated.", playerRank);
                    }
                }
                return new GameResult(true, message, jBackTriggered, true, revolutionTriggered, playerFinished, gameFinished, playerRank, sevenPassTriggered, sevenPassCount);
            } else {
                // 次のプレイヤーに手番を移す
                advanceTurn(context);
            }
            
            String message = "Move applied successfully";
            if (playerFinished) {
                if (gameFinished) {
                    message = String.format("Player finished! Rank: %d. Game finished!", playerRank);
                } else {
                    message = String.format("Player finished! Rank: %d", playerRank);
                }
            }
            if (sevenPassTriggered) {
                message = (message == null || message.isEmpty() ? "" : (message + " | "))
            + String.format("7-pass: %d card(s) transferred.", sevenPassCount);
}
            
            return new GameResult(true, message, jBackTriggered, eightCutTriggered, revolutionTriggered, playerFinished, gameFinished, playerRank, sevenPassTriggered, sevenPassCount );
        } catch (Exception e) {
            return new GameResult(false, "Failed to apply move: " + e.getMessage());
        }
    }
    
    /**
     * パスを処理
     */
    public GameResult processPass(String playerId, GameContext context) {
        if (!playerId.equals(context.getCurrentPlayerId())) {
            return new GameResult(false, "It's not your turn");
        }
        
        // プレイヤーの行動を記録
        context.setPlayerLastAction(playerId, "PASS");
        
        context.incrementPassCount();
        
        // 全プレイヤーが連続でパスした場合、場をクリアして最後にカードを出した人から再開
        int activePlayers = context.getActivePlayers();
        
        // アクティブなプレイヤーが1人以下の場合はゲーム終了
        if (activePlayers <= 1) {
            // 残っているプレイヤーに最終順位を付与
            for (String pid : context.getPlayerOrder()) {
                if (!context.getPlayerRankings().containsKey(pid)) {
                    int rank = context.getNextRank();
                    context.setPlayerRanking(pid, rank);
                    logger.info("最後のプレイヤー {} に {}位を付与", pid, rank);
                }
            }
            context.setGameFinished(true);
            return new GameResult(true, "Game finished! All players have finished.", false, false, false, false, true, null, false, 0);
        }
        
        if (context.getConsecutivePasses() >= activePlayers) {
            String lastPlayerId = context.getLastPlayerId();
            context.clearField();
            
            if (lastPlayerId != null && !context.getFinishedPlayers().contains(lastPlayerId)) {
                // 最後にカードを出したプレイヤーがまだ終了していない場合はそのプレイヤーから再開
                List<Card> lastPlayerHand = context.getPlayerHands().get(lastPlayerId);
                if (lastPlayerHand != null && !lastPlayerHand.isEmpty()) {
                    context.setCurrentPlayerId(lastPlayerId);
                    return new GameResult(true, "Field cleared, " + lastPlayerId + " restarts");
                }
            }
        }
        
        // 場がクリアされなかった場合のみ次のプレイヤーに手番を移す
        advanceTurn(context);
        return new GameResult(true, "Pass processed");
    }
    
    /**
     * 52枚のデッキを作成
     */
    private List<Card> createDeck() {
        List<Card> deck = new ArrayList<>();
        
        for (Card.Suit suit : Card.Suit.values()) {
            for (Card.Rank rank : Card.Rank.values()) {
                deck.add(new Card(suit, rank));
            }
        }
        
        return deck;
    }
    
    /**
     * 特定のカードを持っているプレイヤーを検索
     */
    private String findPlayerWithCard(Map<String, List<Card>> hands, Card targetCard) {
        for (Map.Entry<String, List<Card>> entry : hands.entrySet()) {
            if (entry.getValue().contains(targetCard)) {
                return entry.getKey();
            }
        }
        return null;
    }
    
    /**
     * 次のプレイヤーに手番を移す
     */
    private void advanceTurn(GameContext context) {
        List<String> playerOrder = context.getPlayerOrder();
        String currentPlayer = context.getCurrentPlayerId();
        int currentIndex = playerOrder.indexOf(currentPlayer);
        
        // 次の有効なプレイヤーを探す（まだ上がっていないプレイヤー、かつ手札が残っているプレイヤー）
        for (int i = 1; i <= playerOrder.size(); i++) {
            int nextIndex = (currentIndex + i) % playerOrder.size();
            String nextPlayer = playerOrder.get(nextIndex);
            
            // 終了していないプレイヤーかつ手札が残っているプレイヤー
            if (!context.getFinishedPlayers().contains(nextPlayer)) {
                List<Card> nextPlayerHand = context.getPlayerHands().get(nextPlayer);
                if (nextPlayerHand != null && !nextPlayerHand.isEmpty()) {
                    context.setCurrentPlayerId(nextPlayer);
                    break;
                }
            }
        }
    }
    
    /**
     * ゲームコンテキスト（ゲーム状態を保持）
     */
    public static class GameContext {
        private final String roomId;
        private String currentPlayerId;
        private boolean revolutionActive = false;
        private boolean jBackActive = false;
        private boolean sequenceActive = false;
        private Move lastMove;
        private String lastPlayerId;
        private Map<String, List<Card>> playerHands = new HashMap<>();
        private List<String> playerOrder = new ArrayList<>();
        private List<String> finishedPlayers = new ArrayList<>();
        private int consecutivePasses = 0;
        private Map<String, String> playerLastActions = new HashMap<>(); // プレイヤーの最後の行動
        private Map<String, Integer> playerRankings = new HashMap<>(); // プレイヤーの順位
        private boolean gameFinished = false;
        
        public GameContext(String roomId) {
            this.roomId = roomId;
        }
        
        // Getters and Setters
        public String getRoomId() { return roomId; }
        public String getCurrentPlayerId() { return currentPlayerId; }
        public void setCurrentPlayerId(String currentPlayerId) { 
            this.currentPlayerId = currentPlayerId; 
        }
        public boolean isRevolutionActive() { return revolutionActive; }
        public void setRevolutionActive(boolean revolutionActive) { this.revolutionActive = revolutionActive; }
        
        public boolean isJBackActive() { return jBackActive; }
        public void setJBackActive(boolean jBackActive) { this.jBackActive = jBackActive; }
        
        public boolean isSequenceActive() { return sequenceActive; }
        public void setSequenceActive(boolean sequenceActive) { this.sequenceActive = sequenceActive; }
        
        public Move getLastMove() { return lastMove; }
        public void setLastMove(Move lastMove) { this.lastMove = lastMove; }
        
        public Map<String, String> getPlayerLastActions() { return playerLastActions; }
        public void setPlayerLastAction(String playerId, String action) { 
            this.playerLastActions.put(playerId, action); 
        }
        
        public String getLastPlayerId() { return lastPlayerId; }
        public void setLastPlayerId(String lastPlayerId) { this.lastPlayerId = lastPlayerId; }
        
        public Map<String, List<Card>> getPlayerHands() { return playerHands; }
        public void setPlayerHands(Map<String, List<Card>> playerHands) { this.playerHands = playerHands; }
        
        public List<String> getPlayerOrder() { return playerOrder; }
        public void setPlayerOrder(List<String> playerOrder) { this.playerOrder = playerOrder; }
        
        public List<String> getFinishedPlayers() { return finishedPlayers; }
        public void addFinishedPlayer(String playerId) { 
            if (!finishedPlayers.contains(playerId)) {
                finishedPlayers.add(playerId); 
            }
        }
        
        public int getConsecutivePasses() { return consecutivePasses; }
        public void incrementPassCount() { consecutivePasses++; }
        public void resetPassCount() { consecutivePasses = 0; }
        
        public int getActivePlayers() {
            return playerOrder.size() - finishedPlayers.size();
        }
        
        public void clearField() {
            lastMove = null;
            lastPlayerId = null;
            consecutivePasses = 0;
            jBackActive = false; // Jバック効果も消える
        }
        
        // 順位管理メソッド
        public Map<String, Integer> getPlayerRankings() { return playerRankings; }
        public boolean isGameFinished() { return gameFinished; }
        public void setGameFinished(boolean gameFinished) { this.gameFinished = gameFinished; }
        
        public void setPlayerRanking(String playerId, int rank) {
            playerRankings.put(playerId, rank);
        }
        
        public int getNextRank() {
            return playerRankings.size() + 1;
        }
    }
    // ===== [7渡し] ここから追記（GameEngine.java / ユーティリティ） =====
/** 現在手番から見て次の「有効な」プレイヤー（未上がり & 手札が残っている）を返す。見つからなければ null */
private String findNextActivePlayer(GameContext context) {
    List<String> order = context.getPlayerOrder();
    String cur = context.getCurrentPlayerId();
    int idx = order.indexOf(cur);
    if (idx < 0) return null;

    for (int i = 1; i <= order.size(); i++) {
        String cand = order.get((idx + i) % order.size());
        if (!context.getFinishedPlayers().contains(cand)) {
            List<Card> hand = context.getPlayerHands().get(cand);
            if (hand != null && !hand.isEmpty()) {
                return cand;
            }
        }
    }
    return null;
}
// ===== [7渡し] ここまで追記（GameEngine.java / ユーティリティ） =====

    
    /**
     * ゲーム処理結果
     */
    public static class GameResult {
        private final boolean success;
        private final String message;
        private final boolean jBackTriggered;
        private final boolean eightCutTriggered;
        private final boolean revolutionTriggered;
        private final boolean playerFinished;
        private final boolean gameFinished;
        private final Integer playerRank;
        private final boolean sevenPassTriggered;
        private final int sevenPassCount;
        
        public GameResult(boolean success, String message) {
            this(success, message, false, false, false, false, false, null, false, 0);
        }
        
        public GameResult(boolean success, String message, boolean jBackTriggered, 
                         boolean eightCutTriggered, boolean revolutionTriggered,
                         boolean playerFinished, boolean gameFinished, Integer playerRank,
                         boolean sevenPassTriggered, int sevenPassCount) {
            this.success = success;
            this.message = message;
            this.jBackTriggered = jBackTriggered;
            this.eightCutTriggered = eightCutTriggered;
            this.revolutionTriggered = revolutionTriggered;
            this.playerFinished = playerFinished;
            this.gameFinished = gameFinished;
            this.playerRank = playerRank;
            this.sevenPassTriggered = sevenPassTriggered;
            this.sevenPassCount = sevenPassCount;
        }
        
        public boolean isSuccess() { return success; }
        public String getMessage() { return message; }
        public boolean isJBackTriggered() { return jBackTriggered; }
        public boolean isEightCutTriggered() { return eightCutTriggered; }
        public boolean isRevolutionTriggered() { return revolutionTriggered; }
        public boolean isPlayerFinished() { return playerFinished; }
        public boolean isGameFinished() { return gameFinished; }
        public Integer getPlayerRank() { return playerRank; }
        public boolean isSevenPassTriggered() { return sevenPassTriggered; }
        public int getSevenPassCount() { return sevenPassCount; }
    }
}