package com.tus.daihinmin.engine.ai;

import com.tus.daihinmin.engine.Card;
import com.tus.daihinmin.engine.Move;
import com.tus.daihinmin.rules.RuleEngine;
import com.tus.daihinmin.rules.context.RuleContext;
import com.tus.daihinmin.rules.timing.RuleTiming;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 高速シミュレーション用のヘッドレスゲームエンジン
 * WebSocket通知やログ出力なしで純粋にゲームロジックのみを実行
 */
public class SimulationEngine {
    private final RuleEngine ruleEngine;
    private final Random random;

    public SimulationEngine(RuleEngine ruleEngine) {
        this.ruleEngine = ruleEngine;
        this.random = new Random();
    }

    public SimulationEngine(RuleEngine ruleEngine, long seed) {
        this.ruleEngine = ruleEngine;
        this.random = new Random(seed);
    }

    /**
     * 合法手のリストを取得
     */
    public List<Move> getLegalMoves(SimulationContext context) {
        List<Move> legalMoves = new ArrayList<>();
        String currentPlayerId = context.getCurrentPlayerId();
        List<Card> hand = context.getPlayerHands().get(currentPlayerId);
        
        if (hand == null || hand.isEmpty()) {
            return legalMoves;
        }

        Move lastMove = context.getLastMove();

        // 場に何もない場合、すべての有効な手が可能
        if (lastMove == null) {
            legalMoves.addAll(generateAllValidMoves(hand));
            return legalMoves;
        }

        // 場の手より強い手を探す
        List<Move> allMoves = generateAllValidMoves(hand);
        
        // デバッグログ
        if (allMoves.isEmpty()) {
            System.err.println("WARNING: generateAllValidMoves returned empty for player " + currentPlayerId + 
                " with hand size " + hand.size());
        }
        
        for (Move move : allMoves) {
            try {
                if (move.isStrongerThan(lastMove, context.isRevolutionActive(), context.isJBackActive())) {
                    legalMoves.add(move);
                }
            } catch (Exception e) {
                System.err.println("ERROR: Exception checking if move " + move + " is stronger than " + lastMove + ": " + e.getMessage());
            }
        }

        // デバッグログ
        if (legalMoves.isEmpty() && !allMoves.isEmpty()) {
            System.err.println("INFO: No legal moves found for player " + currentPlayerId + 
                ". Hand size: " + hand.size() + 
                ", All moves generated: " + allMoves.size() + 
                ", Last move: " + lastMove + 
                ", Revolution: " + context.isRevolutionActive() + 
                ", JBack: " + context.isJBackActive());
        }

        // スペ3返しチェック
        if (isJokerSingle(lastMove)) {
            Move spade3 = findSpade3Single(hand);
            if (spade3 != null && !legalMoves.contains(spade3)) {
                legalMoves.add(spade3);
            }
        }

        return legalMoves;
    }

    /**
     * 手を適用してコンテキストを更新
     */
    public void applyMove(SimulationContext context, Move move) {
        String playerId = context.getCurrentPlayerId();
        List<Card> hand = context.getPlayerHands().get(playerId);

        // カードを手札から削除
        hand.removeAll(move.getCards());

        // プレイ履歴に追加
        context.addPlayedCards(move.getCards());

        // 場を更新
        context.setLastMove(move);
        context.setLastPlayerId(playerId);
        context.resetPassCount();

        // ルール評価（RuleSetがある場合）
        if (context.getRuleSet() != null) {
            applyRules(context, playerId, move);
        } else {
            // 基本的な革命ルールのみ
            if (move.isRevolution()) {
                context.setRevolutionActive(! context.isRevolutionActive());
            }
        }

        // プレイヤーが上がったかチェック
        if (hand.isEmpty()) {
            context.finishCurrentPlayer();
            
            // 場をクリア（上がった人が最後に出した）
            if (context.getActivePlayers().size() > 1) {
                context.clearField();
            }
        }

        // 次のターンへ
        if (!context.isGameFinished()) {
            context.advanceTurn();
            
            // 場のクリア判定（全員パス）
            if (context.getConsecutivePasses() >= context.getActivePlayers().size() - 1) {
                context.clearField();
            }
        }
    }

    /**
     * パスを適用
     */
    public void applyPass(SimulationContext context) {
        context.incrementPass();
        
        // 全員がパスしたら場をクリア
        if (context.getConsecutivePasses() >= context.getActivePlayers().size() - 1) {
            context.clearField();
        }
        
        context.advanceTurn();
    }

    /**
     * ゲーム終了までランダムにプレイアウト
     */
    public List<String> playRandomPlayout(SimulationContext context) {
        int maxTurns = 1000; // 無限ループ防止
        int turnCount = 0;
        
        while (!context.isGameFinished() && turnCount < maxTurns) {
            List<Move> legalMoves = getLegalMoves(context);
            
            if (legalMoves.isEmpty()) {
                applyPass(context);
            } else {
                Move randomMove = legalMoves.get(random.nextInt(legalMoves.size()));
                applyMove(context, randomMove);
            }
            
            turnCount++;
        }
        
        return context.getRankings();
    }

    /**
     * すべての有効な手を生成
     */
    private List<Move> generateAllValidMoves(List<Card> hand) {
        List<Move> moves = new ArrayList<>();
        
        if (hand == null || hand.isEmpty()) {
            return moves;
        }
        
        // 単体
        for (Card card : hand) {
            try {
                moves.add(new Move(Collections.singletonList(card)));
            } catch (Exception e) {
                System.err.println("ERROR: Failed to create single move for card " + card + ": " + e.getMessage());
            }
        }

        // ペア、トリプル、クアドラプル
        Map<Card.Rank, List<Card>> byRank = hand.stream()
                .collect(Collectors.groupingBy(Card::getRank));
        
        for (List<Card> cards : byRank.values()) {
            if (cards.size() >= 2) {
                // ペア
                for (int i = 0; i < cards.size(); i++) {
                    for (int j = i + 1; j < cards.size(); j++) {
                        try {
                            moves.add(new Move(Arrays.asList(cards.get(i), cards.get(j))));
                        } catch (Exception e) {
                            System.err.println("ERROR: Failed to create pair move: " + e.getMessage());
                        }
                    }
                }
            }
            if (cards.size() >= 3) {
                // トリプル
                for (int i = 0; i < cards.size(); i++) {
                    for (int j = i + 1; j < cards.size(); j++) {
                        for (int k = j + 1; k < cards.size(); k++) {
                            try {
                                moves.add(new Move(Arrays.asList(cards.get(i), cards.get(j), cards.get(k))));
                            } catch (Exception e) {
                                System.err.println("ERROR: Failed to create triple move: " + e.getMessage());
                            }
                        }
                    }
                }
            }
            if (cards.size() >= 4) {
                // クアドラプル
                try {
                    moves.add(new Move(new ArrayList<>(cards)));
                } catch (Exception e) {
                    System.err.println("ERROR: Failed to create quad move: " + e.getMessage());
                }
            }
        }

        // 階段（簡略版: 同スートの連続3〜5枚）
        Map<Card.Suit, List<Card>> bySuit = hand.stream()
                .filter(c -> c.getRank() != Card.Rank.JOKER)
                .collect(Collectors.groupingBy(Card::getSuit));
        
        for (List<Card> suitCards : bySuit.values()) {
            if (suitCards.size() >= 3) {
                suitCards.sort(Comparator.comparingInt(c -> c.getRank().getValue()));
                // 3〜5枚の階段を試行
                for (int len = 3; len <= Math.min(5, suitCards.size()); len++) {
                    for (int start = 0; start <= suitCards.size() - len; start++) {
                        List<Card> seq = suitCards.subList(start, start + len);
                        if (isConsecutive(seq)) {
                            try {
                                moves.add(new Move(new ArrayList<>(seq)));
                            } catch (Exception e) {
                                System.err.println("ERROR: Failed to create sequence move: " + e.getMessage());
                            }
                        }
                    }
                }
            }
        }

        return moves;
    }

    /**
     * カードが連続しているかチェック
     */
    private boolean isConsecutive(List<Card> cards) {
        if (cards.size() < 2) return false;
        for (int i = 1; i < cards.size(); i++) {
            if (cards.get(i).getRank().getValue() != cards.get(i - 1).getRank().getValue() + 1) {
                return false;
            }
        }
        return true;
    }

    /**
     * ルール適用
     */
    private void applyRules(SimulationContext context, String playerId, Move move) {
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

        // ON_CARD_PLAYEDタイミングのルールを評価
        ruleEngine.evaluateRules(RuleTiming.ON_CARD_PLAYED, ruleContext, context.getRuleSet());
        
        // 状態を更新
        context.setRevolutionActive(ruleContext.isRevolutionActive());
        context.setJBackActive(ruleContext.isJBackActive());
        context.setReverseActive(ruleContext.isReverseActive());
        context.setSequenceActive(ruleContext.isSequenceActive());

        // 8切りや場クリアのチェック
        if (ruleContext.shouldClearField()) {
            context.clearField();
        }

        // スキップのチェック
        if (ruleContext.shouldSkipNextPlayer()) {
            context.setSkipCount(ruleContext.getSkipCount());
        }
    }

    /**
     * ジョーカー単体かチェック
     */
    private boolean isJokerSingle(Move move) {
        return move != null && move.getCards().size() == 1 
                && move.getCards().get(0).getRank() == Card.Rank.JOKER;
    }

    /**
     * スペード3の単体を探す
     */
    private Move findSpade3Single(List<Card> hand) {
        for (Card card : hand) {
            if (card.getRank() == Card.Rank.THREE && card.getSuit() == Card.Suit.SPADES) {
                return new Move(Collections.singletonList(card));
            }
        }
        return null;
    }
}