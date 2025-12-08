package com.tus.daihinmin.engine;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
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
     * RuleEngineを取得
     */
    public RuleEngine getRuleEngine() {
        return ruleEngine;
    }
    
    /**
     * ゲームを初期化（手札分配など）
     */
    public GameContext initializeGame(String roomId, int seats, List<String> playerIds, GameRule rule, RuleSet ruleSet) {
        logger.info("===== GameEngine ruleオンオフ版が読み込まれました =====");

        GameContext context = new GameContext(roomId);
        context.setRule(rule);
        
        // RuleSetが指定されている場合は設定
        if (ruleSet != null) {
            context.setRuleSet(ruleSet);
            logger.info("RuleSet applied: {}", ruleSet.getName());
        }
        
        // ジョーカー枚数を取得（RuleSetから、なければデフォルト1枚）
        int jokerCount = (ruleSet != null) ? ruleSet.getJokerCount() : 1;
        logger.info("ジョーカー枚数: {}枚", jokerCount);
        
        // デッキを作成
        List<Card> deck = createDeck(jokerCount);
        Collections.shuffle(deck);
        
        logger.info("デッキ作成完了: 総カード数={} (標準52枚 + ジョーカー{}枚)", deck.size(), jokerCount);
        
        // 手札の初期化
        Map<String, List<Card>> hands = new HashMap<>();
        for (String playerId : playerIds) {
            hands.put(playerId, new ArrayList<>());
        }
        
        // フェーズ1: 標準デッキ52枚を配る
        List<Card> standardCards = new ArrayList<>();
        List<Card> jokerCards = new ArrayList<>();
        
        for (Card card : deck) {
            if (card.getRank() == Card.Rank.JOKER) {
                jokerCards.add(card);
            } else {
                standardCards.add(card);
            }
        }
        
        logger.info("カード分類: 標準カード{}枚, ジョーカー{}枚", standardCards.size(), jokerCards.size());
        
        // 標準カード52枚を均等に配る
        int cardsPerPlayer = 52 / seats;
        int remainingCards = 52 % seats;
        int cardIndex = 0;
        
        for (int i = 0; i < playerIds.size(); i++) {
            String playerId = playerIds.get(i);
            List<Card> hand = hands.get(playerId);
            
            // 基本枚数を配る
            for (int j = 0; j < cardsPerPlayer; j++) {
                hand.add(standardCards.get(cardIndex++));
            }
            
            // 余りのカードを先頭から配る
            if (i < remainingCards) {
                hand.add(standardCards.get(cardIndex++));
            }
        }
        
        logger.info("標準カード配布完了: 配布済み{}枚", cardIndex);
        
        // フェーズ2: ジョーカーをランダムに配る
        for (Card joker : jokerCards) {
            // ランダムなプレイヤーにジョーカーを配る
            int randomPlayerIndex = (int) (Math.random() * playerIds.size());
            String randomPlayerId = playerIds.get(randomPlayerIndex);
            hands.get(randomPlayerId).add(joker);
            logger.info("ジョーカーを {} に配布", randomPlayerId);
        }
        
        // 全プレイヤーの手札をソート（強い順）
        for (String playerId : playerIds) {
            List<Card> hand = hands.get(playerId);
            Collections.sort(hand, (a, b) -> 
                Integer.compare(b.getRank().getValue(), a.getRank().getValue()));
            logger.info("プレイヤー {} の手札枚数: {}", playerId, hand.size());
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
                // スペ3返し: 場にジョーカーが1枚だけ存在するとき、スペードの3（単体）で返すことを許可
                if (isSpade3Counter(lastMove, move)) {
                    return true;
                }
                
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
        
        if (context.isAwaitingSevenPassSelection()) {
            return new GameResult(false, "Complete pending seven pass selection before playing");
        }
        
        if (!isLegalMove(moveStr, context)) {
            return new GameResult(false, "Illegal move");
        }
        
        try {
            Move move = Move.fromString(moveStr);
            // 場の直前の手を保存（スペ3返し判定で使用）
            Move previousLast = context.getLastMove();
            
            logger.info("プレイヤー {} がカード {} を出そうとしています", playerId, move.getCards());
            
            // プレイヤーの手札からカードを削除
            List<Card> playerHand = context.getPlayerHands().get(playerId);
            playerHand.removeAll(move.getCards());
            
            logger.info("プレイヤー {} の手札削除後の残り枚数: {}", playerId, playerHand.size());
            
            // 場の状態を更新
            context.setLastMove(move);
            context.setLastPlayerId(playerId);
            context.addPlayedCards(move.getCards());
            
            // カードが出されたので連続パス数をリセット
            context.resetPassCount();
            
            // プレイヤーの行動を記録
            context.setPlayerLastAction(playerId, moveStr);
            
            // ルールシステムを使用してルールを評価・適用
            boolean revolutionTriggered = false;
            boolean jBackTriggered = false;
            boolean reverseTriggered = false;
            boolean eightCutTriggered = false;
            boolean skipTriggered = false;
            int skipCount = 0;
            GameContext.PendingSevenPass pendingSevenPass = null;
            
            // スペ3返し判定: 直前の場にジョーカーが1枚だけあり、今回が単体のスペード3なら8切り相当で場を流す
            if (isSpade3Counter(previousLast, move)) {
                eightCutTriggered = true;
                logger.info("スペ3返しが発動: 場を流します (8切り相当)");
            }
            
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
                context.isSequenceActive(),
                context.isReverseActive()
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
                context.setReverseActive(ruleContext.isReverseActive());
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
                context.setReverseActive(ruleContext.isReverseActive());
                
                // 効果フラグの取得
                revolutionTriggered = afterPlayResult.hasTriggeredRule("revolution");
                // スペ3返しで既にeightCutTriggeredが設定されている場合は保持
                eightCutTriggered = eightCutTriggered || ruleContext.shouldClearField();
                skipTriggered = ruleContext.shouldSkipNextPlayer();
                skipCount = ruleContext.getSkipCount();

                if (skipTriggered) {
                    context.setSkipCount(skipCount);
                    logger.info("スキップ効果発動！{} 人スキップされます。", skipCount);
                }
                
                if (reverseTriggered) {
                    logger.info("9リバース効果発動！ターン順が逆回りになります（場が流れるまで維持）");
                }
                
                logger.info("ルール評価完了 - 革命={}, Jバック={}, リバース={}, 8切り={}, スキップ={}", 
                    revolutionTriggered, jBackTriggered, reverseTriggered, eightCutTriggered, skipTriggered);

                // 7渡し（またはGiveHandEffect系）の要求を処理
                pendingSevenPass = prepareSevenPassFromRuleContext(
                    context,
                    playerId,
                    move,
                    ruleContext,
                    jBackTriggered,
                    reverseTriggered,
                    eightCutTriggered,
                    revolutionTriggered,
                    skipTriggered,
                    skipCount
                );
            } else {
                // 旧システム（互換性のため残す）
                logger.info("旧ルールシステムを使用");
                
                // 革命チェック
                if (context.getRule() != null && context.getRule().isEnableRevolution() && move.isRevolution()) {
                    context.setRevolutionActive(!context.isRevolutionActive());
                    revolutionTriggered = true;
                }
                
                // 9リバースチェック（9が含まれる場合）
                boolean hasNine = move.getCards().stream().anyMatch(card -> 
                    card.getRank() == Card.Rank.NINE);
                if (context.getRule() != null && context.getRule().isEnableReverse() && hasNine) {
                    context.setReverseActive(true);
                    logger.info("9リバース効果が発動: ターン順が逆回りになります（場が流れるまで維持）");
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

                if (context.getRule() != null && context.getRule().isEnableSevenPass()) {
                    pendingSevenPass = prepareSevenPassIfNeeded(
                        context,
                        playerId,
                        move,
                        jBackTriggered,
                        reverseTriggered,
                        eightCutTriggered,
                        revolutionTriggered,
                        skipTriggered,
                        skipCount
                    );
                } else {
                    context.clearPendingSevenPass();
                }
            }
            if (context.getRuleSet() == null && context.getRule() == null) {
                pendingSevenPass = prepareSevenPassIfNeeded(
                    context,
                    playerId,
                    move,
                    jBackTriggered,
                    reverseTriggered,
                    eightCutTriggered,
                    revolutionTriggered,
                    skipTriggered,
                    skipCount
                );
            }
            
            if (pendingSevenPass != null) {
                String messageText = String.format(
                    "Select %d card(s) to pass",
                    pendingSevenPass.getRequiredCards()
                );
                return new GameResult(
                    true,
                    messageText,
                    jBackTriggered,
                    reverseTriggered,
                    eightCutTriggered,
                    revolutionTriggered,
                    false,
                    false,
                    null,
                    skipTriggered,
                    skipCount,
                    true,
                    pendingSevenPass.getTargetId(),
                    pendingSevenPass.getRequiredCards()
                );
            }

            return finalizeTurn(
                context,
                playerId,
                jBackTriggered,
                reverseTriggered,
                eightCutTriggered,
                revolutionTriggered,
                skipTriggered,
                skipCount
            );
        } catch (Exception e) {
            return new GameResult(false, "Failed to apply move: " + e.getMessage());
        }
    }

    
    // --- 7渡し関連処理 start ---
    private GameResult finalizeTurn(
        GameContext context,
        String playerId,
        boolean jBackTriggered,
        boolean reverseTriggered,
        boolean eightCutTriggered,
        boolean revolutionTriggered,
        boolean skipTriggered,
        int skipCount
    ) {
        List<Card> playerHand = context.getPlayerHands().get(playerId);
        boolean playerFinished = false;
        boolean gameFinished = false;
        Integer playerRank = null;
        logger.info("手札チェック: プレイヤー {} の手札サイズ = {}", playerId, playerHand != null ? playerHand.size() : 0);

        if (playerHand == null || playerHand.isEmpty()) {
            playerRank = context.getNextRank();
            context.setPlayerRanking(playerId, playerRank);
            context.addFinishedPlayer(playerId);
            playerFinished = true;
            logger.info("プレイヤー {} が {}位で終了", playerId, playerRank);

            if (context.getActivePlayers() <= 1) {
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
            context.clearField();
            String message = "8-cut! Field cleared, same player continues";
            if (playerFinished) {
                if (gameFinished) {
                    message = String.format("Player finished! Rank: %d. Game finished! 8-cut activated.", playerRank);
                } else {
                    message = String.format("Player finished! Rank: %d. 8-cut activated.", playerRank);
                }
            }
            return new GameResult(true, message, jBackTriggered, reverseTriggered, true, revolutionTriggered, playerFinished, gameFinished, playerRank, skipTriggered, skipCount);
        } else {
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
        if (skipTriggered) {
            message += String.format(" Skip effect activated! %d player(s) will be skipped.", skipCount);
        }
    
        return new GameResult(true, message, jBackTriggered, reverseTriggered, eightCutTriggered, revolutionTriggered, playerFinished, gameFinished, playerRank, skipTriggered, skipCount);
    }

    /**
     * ルールエンジン経由で要求されたカード受け渡しを準備する
     * GiveHandEffect がセットした RuleContext のデータを参照し、フロントエンドでの選択待ち状態を作る。
     */
    private GameContext.PendingSevenPass prepareSevenPassFromRuleContext(
        GameContext context,
        String playerId,
        Move move,
        RuleContext ruleContext,
        boolean jBackTriggered,
        boolean reverseTriggered,
        boolean eightCutTriggered,
        boolean revolutionTriggered,
        boolean skipTriggered,
        int skipCount
    ) {
        if (ruleContext == null) {
            return null;
        }

        int required = resolveRequiredGiveHandCount(ruleContext, move);
        if (required <= 0) {
            context.clearPendingSevenPass();
            return null;
        }

        List<Card> giverHand = context.getPlayerHands().get(playerId);
        int available = giverHand != null ? giverHand.size() : 0;
        if (available <= 0) {
            logger.info("7渡し対象の手札がありません: {}", playerId);
            return null;
        }
        if (required > available) {
            logger.warn("7渡しの要求枚数が手札を超えています ({}>{}), 手札枚数に調整します", required, available);
            required = available;
        }
        if (required <= 0) {
            return null;
        }

        String targetId = ruleContext.getData("give_hand_to", String.class);
        List<Card> targetHand = targetId != null ? context.getPlayerHands().get(targetId) : null;
        if (targetId == null || targetId.trim().isEmpty() || context.getFinishedPlayers().contains(targetId) || targetHand == null || targetHand.isEmpty()) {
            targetId = getNextPlayerId(context, playerId);
        }
        if (targetId == null) {
            logger.warn("7渡しの対象プレイヤーが見つかりません");
            return null;
        }

        GameContext.PendingSevenPass pending = new GameContext.PendingSevenPass(
            playerId,
            targetId,
            required,
            jBackTriggered,
            reverseTriggered,
            eightCutTriggered,
            revolutionTriggered,
            skipTriggered,
            skipCount
        );
        context.setPendingSevenPass(pending);
        return pending;
    }

    private int resolveRequiredGiveHandCount(RuleContext ruleContext, Move move) {
        if (ruleContext == null) {
            return 0;
        }

        int required = ruleContext.getIntData("give_hand_required", 0);
        if (required > 0) {
            return required;
        }

        required = ruleContext.getIntData("give_hand_count", 0);
        return Math.max(required, 0);
    }

    private GameContext.PendingSevenPass prepareSevenPassIfNeeded(
        GameContext context,
        String playerId,
        Move move,
        boolean jBackTriggered,
        boolean reverseTriggered,
        boolean eightCutTriggered,
        boolean revolutionTriggered,
        boolean skipTriggered,
        int skipCount
    ) {
        if (move == null) {
            return null;
        }
        int passCount = move.countSevens();
        if (passCount <= 0) {
            context.clearPendingSevenPass();
            return null;
        }

        List<Card> giverHand = context.getPlayerHands().get(playerId);
        int available = giverHand != null ? giverHand.size() : 0;
        if (available <= 0) {
            logger.info("7渡し対象の手札がありません: {}", playerId);
            return null;
        }
        if (passCount > available) {
            logger.warn("7渡しの要求枚数が手札を超えています ({}>{}), 手札枚数に調整します", passCount, available);
            passCount = available;
        }
        if (passCount <= 0) {
            return null;
        }

        String targetId = getNextPlayerId(context, playerId);
        if (targetId == null) {
            logger.warn("7渡しの対象プレイヤーが見つかりません");
            return null;
        }

        GameContext.PendingSevenPass pending = new GameContext.PendingSevenPass(
            playerId,
            targetId,
            passCount,
            jBackTriggered,
            reverseTriggered,
            eightCutTriggered,
            revolutionTriggered,
            skipTriggered,
            skipCount
        );
        context.setPendingSevenPass(pending);
        return pending;
    }

    public GameResult submitSevenPassSelection(String playerId, List<String> cardCodes, GameContext context) {
        if (!context.isAwaitingSevenPassSelection()) {
            return new GameResult(false, "No pending seven pass selection");
        }
        if (cardCodes == null) {
            return new GameResult(false, "No cards provided for seven pass");
        }
        List<Card> cards = new ArrayList<>();
        for (String code : cardCodes) {
            if (code == null || code.trim().isEmpty()) {
                continue;
            }
            cards.add(Card.fromString(code.trim()));
        }
        return resolveSevenPassSelection(playerId, cards, context);
    }

    public GameResult resolvePendingSevenPassAutomatically(GameContext context) {
        GameContext.PendingSevenPass pending = context.getPendingSevenPass();
        if (pending == null) {
            return new GameResult(false, "No pending seven pass selection");
        }
        List<Card> giverHand = context.getPlayerHands().get(pending.getGiverId());
        if (giverHand == null || giverHand.isEmpty()) {
            return new GameResult(false, "No cards available for seven pass");
        }
        List<Card> autoCards = selectCardsToPass(context, giverHand, pending.getRequiredCards());
        return resolveSevenPassSelection(pending.getGiverId(), autoCards, context);
    }

    private GameResult resolveSevenPassSelection(String playerId, List<Card> selectedCards, GameContext context) {
        GameContext.PendingSevenPass pending = context.getPendingSevenPass();
        if (pending == null) {
            return new GameResult(false, "No pending seven pass selection");
        }
        if (!pending.getGiverId().equals(playerId)) {
            return new GameResult(false, "Seven pass selection does not belong to this player");
        }
        if (selectedCards == null || selectedCards.size() != pending.getRequiredCards()) {
            return new GameResult(false, String.format("Select exactly %d card(s)", pending.getRequiredCards()));
        }

        List<Card> giverHand = context.getPlayerHands().get(playerId);
        if (giverHand == null || !giverHand.containsAll(selectedCards)) {
            return new GameResult(false, "Selected cards are not in hand");
        }

        transferSevenPassCards(context, playerId, pending.getTargetId(), selectedCards);
        context.clearPendingSevenPass();

        return finalizeTurn(
            context,
            playerId,
            pending.isJBackTriggered(),
            pending.isReverseTriggered(),
            pending.isEightCutTriggered(),
            pending.isRevolutionTriggered(),
            pending.isSkipTriggered(),
            pending.getSkipCount()
        );
    }

    private void transferSevenPassCards(GameContext ctx, String playerId, String targetId, List<Card> toPass) {
        if (toPass == null || toPass.isEmpty()) {
            return;
        }
        List<Card> giverHand = ctx.getPlayerHands().getOrDefault(playerId, new ArrayList<>());
        List<Card> takerHand = ctx.getPlayerHands().getOrDefault(targetId, new ArrayList<>());

        for (Card card : toPass) {
            if (!giverHand.remove(card)) {
                throw new IllegalArgumentException("Failed to remove card during seven pass: " + card);
            }
            takerHand.add(card);
        }

        Comparator<Card> descComparator = (a, b) -> Integer.compare(b.getRank().getValue(), a.getRank().getValue());
        takerHand.sort(descComparator);
        giverHand.sort(descComparator);

        ctx.getPlayerHands().put(playerId, giverHand);
        ctx.getPlayerHands().put(targetId, takerHand);
        logger.info("[7渡し] {} -> {} へ {} 枚: {}", playerId, targetId, toPass.size(), toPass);
    }

    private List<Card> selectCardsToPass(GameContext ctx, List<Card> hand, int n) {
        if (hand == null) {
            return new ArrayList<>();
        }
        n = Math.max(0, Math.min(n, hand.size()));
        if (n == 0) return new ArrayList<>();

        boolean rev = ctx.isRevolutionActive();
        boolean jback = ctx.isJBackActive();

        List<Card> sorted = new ArrayList<>(hand);
        sorted.sort((a, b) -> compareByCurrentStrength(a, b, rev, jback));

        return new ArrayList<>(sorted.subList(0, n));
    }

    private int compareByCurrentStrength(Card a, Card b, boolean rev, boolean jback) {
        int va = a.getRank().getValue();
        int vb = b.getRank().getValue();
        boolean reversed = rev ^ jback;

        if (!reversed) {
            return Integer.compare(va, vb);
        } else {
            return Integer.compare(vb, va);
        }
    }

    private String getNextPlayerId(GameContext ctx, String playerId) {
        List<String> order = ctx.getPlayerOrder();
        int idx = order.indexOf(playerId);
        if (idx < 0 || order.isEmpty()) return null;

        for (int k = 1; k <= order.size(); k++) {
            String cand = order.get((idx + k) % order.size());
            if (ctx.getFinishedPlayers().contains(cand)) {
                continue;
            }
            List<Card> hand = ctx.getPlayerHands().get(cand);
            if (hand == null || hand.isEmpty()) {
                continue;
            }
            return cand;
        }
        return null;
    }
    
    /**
     * スペ3返し判定: 場に単体ジョーカーがあり、今回が単体スペード3の場合に true を返す
     */
    private boolean isSpade3Counter(Move lastMove, Move currentMove) {
        if (lastMove == null || currentMove == null) {
            logger.debug("スペ3返しチェック: lastMove={}, currentMove={}", lastMove, currentMove);
            return false;
        }
        
        // 場の手が単体のジョーカーかチェック
        if (lastMove.getType() != Move.Type.SINGLE || lastMove.getCards() == null || lastMove.getCards().size() != 1) {
            logger.debug("スペ3返しチェック: 場の手が単体ではない type={}, size={}", lastMove.getType(), lastMove.getCards() != null ? lastMove.getCards().size() : 0);
            return false;
        }
        if (lastMove.getCards().get(0).getRank() != Card.Rank.JOKER) {
            logger.debug("スペ3返しチェック: 場の手がジョーカーではない rank={}", lastMove.getCards().get(0).getRank());
            return false;
        }
        
        // 今回の手が単体のスペード3かチェック
        if (currentMove.getType() != Move.Type.SINGLE || currentMove.getCards() == null || currentMove.getCards().size() != 1) {
            logger.debug("スペ3返しチェック: 今回の手が単体ではない type={}, size={}", currentMove.getType(), currentMove.getCards() != null ? currentMove.getCards().size() : 0);
            return false;
        }
        Card played = currentMove.getCards().get(0);
        boolean result = played.getRank() == Card.Rank.THREE && played.getSuit() == Card.Suit.SPADES;
        logger.info("スペ3返しチェック: played={}, rank={}, suit={}, result={}", played, played.getRank(), played.getSuit(), result);
        return result;
    }
    // --- 7渡し関連処理 end ---

    /**
     * パスを処理
     */
    public GameResult processPass(String playerId, GameContext context) {
        if (!playerId.equals(context.getCurrentPlayerId())) {
            return new GameResult(false, "It's not your turn");
        }

        if (context.isAwaitingSevenPassSelection()) {
            return new GameResult(false, "Complete pending seven pass selection before passing");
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
            return new GameResult(true, "Game finished! All players have finished.", false, false, false, false, false, true, null, false, 0);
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
     * デッキを作成（標準52枚 + 指定枚数のジョーカー）
     * @param jokerCount ジョーカーの枚数（0～2枚を推奨）
     * @return 作成されたデッキ
     */
    private List<Card> createDeck(int jokerCount) {
        List<Card> deck = new ArrayList<>();
        
        // 標準デッキ: 各スート 13 枚（3 ～ A, 2）
        for (Card.Suit suit : Card.Suit.values()) {
            for (Card.Rank rank : Card.Rank.values()) {
                // ジョーカーはスートを持たないため、ここでは追加しない
                if (rank == Card.Rank.JOKER) continue;
                deck.add(new Card(suit, rank));
            }
        }
        
        // 指定枚数のジョーカーを追加
        for (int i = 0; i < jokerCount; i++) {
            deck.add(new Card(null, Card.Rank.JOKER));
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

    int skipCount = context.getSkipCount(); // contextに残っているスキップ数
    int playersChecked = 0;
    
    // リバース状態の場合は逆回り
    int direction = context.isReverseActive() ? -1 : 1;
    logger.info("advanceTurn: リバース状態={}, 方向={}", context.isReverseActive(), direction > 0 ? "時計回り" : "反時計回り");

    while (playersChecked < playerOrder.size()) {
        currentIndex = (currentIndex + direction + playerOrder.size()) % playerOrder.size();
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
        private boolean reverseActive = false;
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
        private PendingSevenPass pendingSevenPass;
        private List<Card> playedCardHistory = new ArrayList<>();

        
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
        
        public boolean isReverseActive() { return reverseActive; }
        public void setReverseActive(boolean reverseActive) { this.reverseActive = reverseActive; }
        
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
        public PendingSevenPass getPendingSevenPass() { return pendingSevenPass; }
        public void setPendingSevenPass(PendingSevenPass pendingSevenPass) { this.pendingSevenPass = pendingSevenPass; }
        public void clearPendingSevenPass() { this.pendingSevenPass = null; }
        public boolean isAwaitingSevenPassSelection() { return pendingSevenPass != null; }

        
        public void clearField() {
            lastMove = null;
            lastPlayerId = null;
            consecutivePasses = 0;
            jBackActive = false; // Jバック効果も消える
            reverseActive = false; // リバース効果も消える（場が流れたら解除）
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

        public void addPlayedCards(List<Card> cards) {
            if (cards == null || cards.isEmpty()) {
                return;
            }
            for (Card card : cards) {
                if (card == null) {
                    continue;
                }
                playedCardHistory.add(new Card(card.getSuit(), card.getRank()));
            }
        }

        public List<Card> getPlayedCardHistory() {
            return Collections.unmodifiableList(playedCardHistory);
        }

        public static class PendingSevenPass {
            private final String giverId;
            private final String targetId;
            private final int requiredCards;
            private final boolean jBackTriggered;
            private final boolean reverseTriggered;
            private final boolean eightCutTriggered;
            private final boolean revolutionTriggered;
            private final boolean skipTriggered;
            private final int skipCount;

            public PendingSevenPass(
                String giverId,
                String targetId,
                int requiredCards,
                boolean jBackTriggered,
                boolean reverseTriggered,
                boolean eightCutTriggered,
                boolean revolutionTriggered,
                boolean skipTriggered,
                int skipCount
            ) {
                this.giverId = giverId;
                this.targetId = targetId;
                this.requiredCards = requiredCards;
                this.jBackTriggered = jBackTriggered;
                this.reverseTriggered = reverseTriggered;
                this.eightCutTriggered = eightCutTriggered;
                this.revolutionTriggered = revolutionTriggered;
                this.skipTriggered = skipTriggered;
                this.skipCount = skipCount;
            }

            public String getGiverId() { return giverId; }
            public String getTargetId() { return targetId; }
            public int getRequiredCards() { return requiredCards; }
            public boolean isJBackTriggered() { return jBackTriggered; }
            public boolean isReverseTriggered() {return reverseTriggered; }
            public boolean isEightCutTriggered() { return eightCutTriggered; }
            public boolean isRevolutionTriggered() { return revolutionTriggered; }
            public boolean isSkipTriggered() { return skipTriggered; }
            public int getSkipCount() { return skipCount; }
        }

    }
    
    /**
     * ゲーム処理結果
     */
    public static class GameResult {
        private final boolean success;
        private final String message;
        private final boolean jBackTriggered;
        private final boolean reverseTriggered;
        private final boolean eightCutTriggered;
        private final boolean skipTriggered;
        private final int skipCount;
        //private final int skippedPlayers;
        private final boolean revolutionTriggered;
        private final boolean playerFinished;
        private final boolean gameFinished;
        private final Integer playerRank;
        private final boolean awaitingSevenPassSelection;
        private final String sevenPassTargetId;
        private final int sevenPassCount;
        
        public GameResult(boolean success, String message) {
            this(success, message, false, false, false, false, false, false, null, false, 0, false, null, 0);
        }
        
        public GameResult(boolean success, String message, boolean jBackTriggered, boolean reverseTriggered, 
                         boolean eightCutTriggered, boolean revolutionTriggered,
                         boolean playerFinished, boolean gameFinished, Integer playerRank, 
                         boolean skipTriggered ,int skipCount) {
            this(success, message, jBackTriggered, reverseTriggered, eightCutTriggered, revolutionTriggered, playerFinished, gameFinished, playerRank, skipTriggered, skipCount, false, null, 0);
        }

        public GameResult(boolean success, String message, boolean jBackTriggered, boolean reverseTriggered, 
                         boolean eightCutTriggered, boolean revolutionTriggered,
                         boolean playerFinished, boolean gameFinished, Integer playerRank, 
                         boolean skipTriggered ,int skipCount, boolean awaitingSevenPassSelection,
                         String sevenPassTargetId, int sevenPassCount) {
            this.success = success;
            this.message = message;
            this.jBackTriggered = jBackTriggered;
            this.reverseTriggered = reverseTriggered;
            this.eightCutTriggered = eightCutTriggered;
            this.revolutionTriggered = revolutionTriggered;
            this.playerFinished = playerFinished;
            this.gameFinished = gameFinished;
            this.playerRank = playerRank;
            this.skipTriggered = skipTriggered;
            this.skipCount = skipCount;
            this.awaitingSevenPassSelection = awaitingSevenPassSelection;
            this.sevenPassTargetId = sevenPassTargetId;
            this.sevenPassCount = sevenPassCount;
        }
        
        public boolean isSuccess() { return success; }
        public String getMessage() { return message; }
        public boolean isJBackTriggered() { return jBackTriggered; }
        public boolean isReverseTriggered() { return reverseTriggered; }
        public boolean isEightCutTriggered() { return eightCutTriggered; }
        public boolean isSkipTriggered() { return skipTriggered; }
        public int getSkipCount() { return skipCount;}
        public boolean isRevolutionTriggered() { return revolutionTriggered; }
        public boolean isPlayerFinished() { return playerFinished; }
        public boolean isGameFinished() { return gameFinished; }
        public Integer getPlayerRank() { return playerRank; }
        public boolean isAwaitingSevenPassSelection() { return awaitingSevenPassSelection; }
        public String getSevenPassTargetId() { return sevenPassTargetId; }
        public int getSevenPassCount() { return sevenPassCount; }
    }
}
