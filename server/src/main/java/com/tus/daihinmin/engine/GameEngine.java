package com.tus.daihinmin.engine;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import com.tus.daihinmin.rules.GameRule;
import com.tus.daihinmin.rules.RuleEngine;
import com.tus.daihinmin.rules.context.RuleContext;
import com.tus.daihinmin.rules.model.RuleSet;
import com.tus.daihinmin.rules.timing.RuleTiming;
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
    private final RuleEngine ruleEngine;
    
    public GameEngine(RuleEngine ruleEngine) {
        this.ruleEngine = ruleEngine;
    }
    
    /**
     * ゲームを初期化（手札分配など）
     */
    public GameContext initializeGame(String roomId, int seats, List<String> playerIds, GameRule rule) {
        logger.info("===== GameEngine ruleオンオフ版が読み込まれました =====");

        GameContext context = new GameContext(roomId);
        context.setRule(rule);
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
            
            // ルールシステムを使用してルールを評価・適用
            boolean revolutionTriggered = false;
            boolean jBackTriggered = false;
            boolean eightCutTriggered = false;
            boolean skipTriggered = false;
            int skipCount = 0;
            
            // RuleContextを作成
            RuleContext ruleContext = RuleEngine.createContext(
                playerId,
                move.getCards(),
                move,
                context.getLastMove(),
                context.getLastPlayerId(),
                context.getPlayerHands(),
                context.getPlayerOrder(),
                context.getConsecutivePasses(),
                context.isRevolutionActive(),
                context.isJBackActive(),
                context.isSequenceActive()
            );
            
            // RuleSetが設定されている場合はルールエンジンを使用
            if (context.getRuleSet() != null) {
                logger.info("新しいルールシステムを使用してルール評価");
                
                // ON_CARD_PLAYEDタイミングのルールを評価（Jバックなど）
                RuleEngine.RuleEvaluationResult onPlayResult = ruleEngine.evaluateRules(
                    RuleTiming.ON_CARD_PLAYED,
                    ruleContext,
                    context.getRuleSet()
                );
                
                // ON_CARD_PLAYEDの評価結果を反映
                context.setRevolutionActive(ruleContext.isRevolutionActive());
                context.setJBackActive(ruleContext.isJBackActive());
                context.setSequenceActive(ruleContext.isSequenceActive());
                
                // Jバックの発動をチェック
                if (onPlayResult.hasTriggeredRule("j_back")) {
                    jBackTriggered = true;
                    logger.info("Jバック効果が発動: 新しい状態={}", context.isJBackActive());
                }
                
                // AFTER_CARD_PLAYEDタイミングのルールを評価（8切り、革命、5飛びなど）
                RuleEngine.RuleEvaluationResult afterPlayResult = ruleEngine.evaluateRules(
                    RuleTiming.AFTER_CARD_PLAYED,
                    ruleContext,
                    context.getRuleSet()
                );
                
                // AFTER_CARD_PLAYEDの評価結果を反映
                context.setRevolutionActive(ruleContext.isRevolutionActive());
                context.setJBackActive(ruleContext.isJBackActive());
                context.setSequenceActive(ruleContext.isSequenceActive());
                
                // 効果フラグの取得
                revolutionTriggered = afterPlayResult.hasTriggeredRule("revolution");
                eightCutTriggered = ruleContext.shouldClearField();
                skipTriggered = ruleContext.shouldSkipNextPlayer();
                skipCount = ruleContext.getSkipCount();
                
                if (skipTriggered) {
                    context.setSkipCount(skipCount);
                    logger.info("スキップ効果発動！{} 人スキップされます。", skipCount);
                }
                
                logger.info("ルール評価完了 - 革命={}, Jバック={}, 8切り={}, スキップ={}", 
                    revolutionTriggered, jBackTriggered, eightCutTriggered, skipTriggered);
            } else {
                // 旧システム（互換性のため残す）
                logger.info("旧ルールシステムを使用");
                
                // 革命チェック
                if (context.getRule() != null && context.getRule().isEnableRevolution() && move.isRevolution()) {
                    context.setRevolutionActive(!context.isRevolutionActive());
                    revolutionTriggered = true;
                }
                
                // 階段（シーケンス）チェック
                if (context.getRule() != null && context.getRule().isEnableSequence() && move.getType() == Move.Type.SEQUENCE) {
                    context.setSequenceActive(true);
                } else {
                    context.setSequenceActive(false);
                }
                
                // Jバックチェック（Jが含まれる場合）
                boolean hasJack = move.getCards().stream().anyMatch(card -> 
                    card.getRank() == Card.Rank.JACK);
                logger.info("Jバックチェック: カードにJが含まれる={}, 現在のJバック状態={}", hasJack, context.isJBackActive());
                if (context.getRule() != null && context.getRule().isEnableJBack() && hasJack) {
                    boolean oldState = context.isJBackActive();
                    context.setJBackActive(!context.isJBackActive());
                    jBackTriggered = true;
                    logger.info("Jバック効果が発動: 旧状態={}, 新しい状態={}", oldState, context.isJBackActive());
                }
                
                // 8切りチェック（8が含まれる場合）
                boolean hasEight = move.getCards().stream().anyMatch(card -> 
                    card.getRank() == Card.Rank.EIGHT);
                if (context.getRule() != null && context.getRule().isEnableEightCut() && hasEight) {
                    eightCutTriggered = true;
                }

                // スキップ効果チェック（例：5を出したら1人スキップ）
                // 5の枚数をカウント
                long fiveCount = move.getCards().stream()
                    .filter(card -> card.getRank() == Card.Rank.FIVE)
                    .count();
                skipCount += fiveCount; // 5の枚数分スキップカウントを増やす

                if (context.getRule() != null && context.getRule().isEnableFiveSkip() && fiveCount > 0) {
                    skipTriggered = true;
                    skipCount = Math.min(skipCount, context.getActivePlayers()-1);
                    context.setSkipCount(skipCount);
                    logger.info("スキップ効果発動！{} 人スキップされます。", skipCount);
                }
            }
                        handleSevenPassing(context, playerId, move); // ←ここ！
            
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
                
                // 残り1人になったら終了
                if (context.getActivePlayers() <= 1) {
                    // 残っているプレイヤーに最終順位を付与
                    for (String pid : context.getPlayerOrder()) {
                        if (!context.getPlayerRankings().containsKey(pid)) {
                            int rank = context.getNextRank();
                            context.setPlayerRanking(pid, rank);
                            logger.info("最後のプレイヤー {} に {}位を付与", pid, rank);
                        }
                    }
                    context.setGameFinished(true);
                    gameFinished = true;
                    logger.info("ゲーム終了");
                }
            }
            
            if (eightCutTriggered) {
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
                return new GameResult(true, message, jBackTriggered, true, revolutionTriggered, playerFinished, gameFinished, playerRank,skipTriggered, skipCount);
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
            // スキップ効果があればメッセージに追加
            if (skipTriggered) {
                message += String.format(" Skip effect activated! %d player(s) will be skipped.", skipCount);
            }

            
            return new GameResult(true, message, jBackTriggered, eightCutTriggered, revolutionTriggered, playerFinished, gameFinished, playerRank, skipTriggered, skipCount);
        } catch (Exception e) {
            return new GameResult(false, "Failed to apply move: " + e.getMessage());
        }
    }


    // --- 7渡し 変更点 start (GameEngine クラス内に追記) ---
/**
 * 7渡しの処理：今回の手に含まれる 7 の枚数だけ、
 * 現手番プレイヤー -> 次手番プレイヤーへカードを渡す
 */
private void handleSevenPassing(GameContext ctx, String playerId, Move move) {
    if (move == null || move.getCards() == null) return;
    int passCount = move.countSevens();
    if (passCount <= 0) return; // 7 を出していなければ何もしない

    // 次のプレイヤー
    String targetId = getNextPlayerId(ctx, playerId);
    if (targetId == null) return;

    List<Card> giverHand  = ctx.getPlayerHands().getOrDefault(playerId, new ArrayList<>());
    List<Card> takerHand  = ctx.getPlayerHands().getOrDefault(targetId, new ArrayList<>());

    // 渡すカードを選ぶ（暫定：常に最弱から）
    List<Card> toPass = selectCardsToPass(ctx, giverHand, passCount);

    // 手札移動（サーバ側で厳密に管理）
    for (Card c : toPass) {
        // remove は equals/hashCode 実装があるので1枚ずつでOK
        giverHand.remove(c);
        takerHand.add(c);
    }

    // 受け取り側手札を強い順/弱い順いずれかでソート（既存の初期配布と同じ基準に合わせる）
    Collections.sort(takerHand, (a, b) -> Integer.compare(b.getRank().getValue(), a.getRank().getValue()));
    Collections.sort(giverHand, (a, b) -> Integer.compare(b.getRank().getValue(), a.getRank().getValue()));

    // 反映
    ctx.getPlayerHands().put(playerId, giverHand);
    ctx.getPlayerHands().put(targetId, takerHand);

    // クライアント通知用にメッセージ（任意）
    // ここは既存の GameStateMessage / ログ機構に合わせて適宜
    logger.info("[7渡し] {} -> {} へ {} 枚: {}", playerId, targetId, passCount, toPass);

    // もし GameStateMessage にイベント配列等があるならここで push:
    // ctx.addEventMessage(String.format("7渡し: %s が %s に %d 枚を渡した", name(playerId), name(targetId), passCount));
}

/**
 * 渡すカードの選定（最弱から n 枚）
 * 将来的に「人間はUIで選択」に差し替える時は、このメソッドだけ置き換えればOK。
 */
private List<Card> selectCardsToPass(GameContext ctx, List<Card> hand, int n) {
    n = Math.max(0, Math.min(n, hand.size()));
    if (n == 0) return new ArrayList<>();

    // いまの強弱（革命/Jバック）を考慮した昇順ソートで n 枚ピック
    boolean rev   = ctx.isRevolutionActive();
    boolean jback = ctx.isJBackActive();

    List<Card> sorted = new ArrayList<>(hand);
    sorted.sort((a, b) -> compareByCurrentStrength(a, b, rev, jback));

    return new ArrayList<>(sorted.subList(0, n));
}

/**
 * 現在の強弱に基づく比較（簡易版）
 * 基本は Rank.getValue() を使い、革命時は大小反転、Jバックは（実装に合わせて）全体反転として簡略化。
 * ※ あなたの既存ルールに厳密に合わせるなら、ここを一箇所調整すれば OK。
 */
private int compareByCurrentStrength(Card a, Card b, boolean rev, boolean jback) {
    int va = a.getRank().getValue();
    int vb = b.getRank().getValue();

    // ここでは「Jバックは並びを反転」と単純化（プロジェクトの定義に合わせて調整可）
    // 反転の偶奇で正負が決まるイメージ（rev xor jback）
    boolean reversed = rev ^ jback;

    if (!reversed) {
        // 通常：小さい方が弱い
        return Integer.compare(va, vb);
    } else {
        // 反転：大きい方が弱い
        return Integer.compare(vb, va);
    }
}

// ユーティリティ：次プレイヤーIDを取得（既存の順番管理に合わせる）
// すでに似たメソッドがあればそちらを使ってOK
private String getNextPlayerId(GameContext ctx, String playerId) {
    List<String> order = ctx.getPlayerOrder();
    int idx = order.indexOf(playerId);
    if (idx < 0) return null;
    for (int k = 1; k <= order.size(); k++) {
        String cand = order.get((idx + k) % order.size());
        // 既に上がった/抜けたプレイヤーはスキップする等、あなたのルールに合わせて必要なら判定
        return cand;
    }
    return null;
}
// --- 7渡し 変更点 end ---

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
            return new GameResult(true, "Game finished! All players have finished.", false, false, false, false, true, null, false,0);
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
     * 52枚のデッキを作成 + ジョーカーカード
     * 標準デッキ（52枚）にジョーカーカード（1-2枚）を追加可能
     */
    private List<Card> createDeck() {
        List<Card> deck = new ArrayList<>();
        
        // 標準デッキ: 各スート 13 枚（3 ～ A, 2）
        for (Card.Suit suit : Card.Suit.values()) {
            for (Card.Rank rank : Card.Rank.values()) {
                // ジョーカーはスートを持たないため、ここでは追加しない
                if (rank == Card.Rank.JOKER) continue;
                deck.add(new Card(suit, rank));
            }
        }
        
        // ジョーカーカードを追加（オプション）
        // 標準的には 1～2 枚のジョーカーをゲームに含める
        deck.add(new Card(null, Card.Rank.JOKER));  // ジョーカー 1 枚
        // deck.add(new Card(null, Card.Rank.JOKER));  // ジョーカー 2 枚目（必要に応じて有効化）
        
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

    int skipCount = context.getSkipCount(); // contextに残っているスキップ数
    int playersChecked = 0;

    while (playersChecked < playerOrder.size()) {
        currentIndex = (currentIndex + 1) % playerOrder.size();
        String nextPlayer = playerOrder.get(currentIndex);

        // 上がっていない＆手札が残っている
        if (!context.getFinishedPlayers().contains(nextPlayer)
            && !context.getPlayerHands().get(nextPlayer).isEmpty()) {

            if (skipCount > 0) {
                // スキップ処理
                context.setPlayerLastAction(nextPlayer, "Pass");
                context.incrementPassCount();
                logger.info("プレイヤー {} は自動パスされました", nextPlayer);
                skipCount--; // 残りスキップを減らす
                context.setSkipCount(skipCount); // contextに保持
            } else {
                // スキップが残っていなければこのプレイヤーにターン
                context.setCurrentPlayerId(nextPlayer);
                context.setSkipCount(0); // スキップ使い切った
                break;
            }
        }

        playersChecked++;
    }
}

    /**
     * ゲームコンテキスト（ゲーム状態を保持）
     */
    public static class GameContext {
        private final String roomId;
         private GameRule rule;
        private RuleSet ruleSet;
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
        private int skipCount = 0; // 何人スキップするか

        
        // Getters and Setters
        public String getRoomId() { return roomId; }
        public String getCurrentPlayerId() { return currentPlayerId; }
        public void setCurrentPlayerId(String currentPlayerId) { 
            this.currentPlayerId = currentPlayerId; 
        }
        public GameContext(String roomId) {
        this.roomId = roomId;
        }
        public GameRule getRule() {
            // RuleSetが設定されている場合はGameRuleを使用しない
            if (ruleSet != null) {
                return null;
            }
            return rule;
        }
        public void setRule(GameRule rule) {
            this.rule = rule;
        }
        
        public RuleSet getRuleSet() {
            return ruleSet;
        }
        public void setRuleSet(RuleSet ruleSet) {
            this.ruleSet = ruleSet;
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

        public int getSkipCount() { return skipCount; }//スキップカウントのゲッター
        public void setSkipCount(int skipCount) { this.skipCount = skipCount; }

        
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
    
    /**
     * ゲーム処理結果
     */
    public static class GameResult {
        private final boolean success;
        private final String message;
        private final boolean jBackTriggered;
        private final boolean eightCutTriggered;
        private final boolean skipTriggered;
        private final int skipCount;
        //private final int skippedPlayers;
        private final boolean revolutionTriggered;
        private final boolean playerFinished;
        private final boolean gameFinished;
        private final Integer playerRank;
        
        public GameResult(boolean success, String message) {
            this(success, message, false, false, false, false, false, null, false,0);
        }
        
        public GameResult(boolean success, String message, boolean jBackTriggered, 
                         boolean eightCutTriggered, boolean revolutionTriggered,
                         boolean playerFinished, boolean gameFinished, Integer playerRank, 
                         boolean skipTriggered ,int skipCount) {
            this.success = success;
            this.message = message;
            this.jBackTriggered = jBackTriggered;
            this.eightCutTriggered = eightCutTriggered;
            this.revolutionTriggered = revolutionTriggered;
            this.playerFinished = playerFinished;
            this.gameFinished = gameFinished;
            this.playerRank = playerRank;
            this.skipTriggered = skipTriggered;
            this.skipCount = skipCount;
        }
        
        public boolean isSuccess() { return success; }
        public String getMessage() { return message; }
        public boolean isJBackTriggered() { return jBackTriggered; }
        public boolean isEightCutTriggered() { return eightCutTriggered; }
        public boolean isSkipTriggered() { return skipTriggered; }
        public int getSkipCount() { return skipCount;}
        public boolean isRevolutionTriggered() { return revolutionTriggered; }
        public boolean isPlayerFinished() { return playerFinished; }
        public boolean isGameFinished() { return gameFinished; }
        public Integer getPlayerRank() { return playerRank; }
    }
}