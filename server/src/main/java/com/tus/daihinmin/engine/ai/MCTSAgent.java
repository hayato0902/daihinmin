package com.tus.daihinmin.engine.ai;

import com.tus.daihinmin.engine.Card;
import com.tus.daihinmin.engine.GameEngine;
import com.tus.daihinmin.engine.Move;
import com.tus.daihinmin.rules.RuleEngine;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;

/**
 * MCTS（モンテカルロ木探索）を使用した大富豪AI
 * 相手の手札を予測しながら最適な手を探索
 */
public class MCTSAgent {
    private static final Logger logger = LoggerFactory.getLogger(MCTSAgent.class);
    
    private static final int DEFAULT_SIMULATION_TIME_MS = 900; // 1秒弱
    private static final double DEFAULT_EXPLORATION_CONSTANT = 1.41; // √2
    
    private final RuleEngine ruleEngine;
    private final SimulationEngine simulationEngine;
    private final Random random;
    private final int simulationTimeMs;
    private final double explorationConstant;

    public MCTSAgent(RuleEngine ruleEngine) {
        this(ruleEngine, DEFAULT_SIMULATION_TIME_MS, DEFAULT_EXPLORATION_CONSTANT);
    }
    
    public MCTSAgent(RuleEngine ruleEngine, int simulationTimeMs, double explorationConstant) {
        this.ruleEngine = ruleEngine;
        this.simulationEngine = new SimulationEngine(ruleEngine);
        this.random = new Random();
        this.simulationTimeMs = simulationTimeMs;
        this.explorationConstant = explorationConstant;
    }

    /**
     * 最適な手を見つける（メインエントリポイント）
     */
    public String findBestMove(GameEngine.GameContext gameContext, String playerId) {
        // まず実際の手札で合法手があるかチェック
        List<Card> hand = gameContext.getPlayerHands().get(playerId);
        if (hand == null || hand.isEmpty()) {
            logger.warn("MCTS: Player {} has no cards, passing", playerId);
            return null;
        }
        
        // 実際のゲーム状態から直接合法手を生成（determinization前）
        List<Move> realLegalMoves = generateLegalMovesFromRealState(gameContext, playerId);
        
        if (realLegalMoves.isEmpty()) {
            logger.info("MCTS: Player {} has no legal moves in real state, must pass. Hand: {}, Last move: {}", 
                playerId, hand.size(), gameContext.getLastMove());
            return null;
        }
        
        logger.debug("MCTS: Player {} has {} legal moves available (from real state)", playerId, realLegalMoves.size());
        
        // MCTS探索を実行
        long startTime = System.currentTimeMillis();
        long endTime = startTime + simulationTimeMs;
        
        MCTSNode root = new MCTSNode(null, null);
        int simulationCount = 0;
        int failedDeterminizations = 0;

        while (System.currentTimeMillis() < endTime && simulationCount < 10000) {
            try {
                // 1. Determinize（世界をサンプリング）
                SimulationContext world = createDeterminizedWorld(gameContext, playerId);
                
                // 2. Select & Expand
                MCTSNode leaf = selectAndExpand(root, world);
                
                // 3. Simulate（プレイアウト）
                double result = simulate(world, playerId);
                
                // 4. Backpropagate
                leaf.backpropagate(result);
                
                simulationCount++;
            } catch (Exception e) {
                failedDeterminizations++;
                if (failedDeterminizations > 100) {
                    logger.error("MCTS: Too many failed determinizations ({}), aborting", failedDeterminizations);
                    break;
                }
            }
        }

        logger.debug("MCTS completed {} simulations for player {} ({} failed)", simulationCount, playerId, failedDeterminizations);

        // MCTSの結果から最良の手を選択
        MCTSNode bestChild = root.getMostVisitedChild();
        if (bestChild != null && bestChild.getMove() != null) {
            Move bestMove = bestChild.getMove();
            double winRate = bestChild.getVisits() > 0 ? (bestChild.getWins() / bestChild.getVisits()) * 100 : 0;
            logger.info("MCTS selected move: {} (visits: {}, win rate: {:.2f}%)", 
                    bestMove, bestChild.getVisits(), winRate);
            return bestMove.toString();
        }
        
        // MCTSが失敗した場合、実際の合法手からランダムに選択
        logger.warn("MCTS failed to find best move (simulations: {}), using fallback random selection from {} legal moves", 
            simulationCount, realLegalMoves.size());
        Move randomMove = realLegalMoves.get(random.nextInt(realLegalMoves.size()));
        logger.info("MCTS fallback selected: {}", randomMove);
        return randomMove.toString();
    }
    
    /**
     * 実際のゲーム状態から合法手を生成（AutoPlayAgentのロジックを使用）
     */
    private List<Move> generateLegalMovesFromRealState(GameEngine.GameContext gameContext, String playerId) {
        List<Move> legalMoves = new ArrayList<>();
        List<Card> hand = gameContext.getPlayerHands().get(playerId);
        
        if (hand == null || hand.isEmpty()) {
            return legalMoves;
        }
        
        Move lastMove = gameContext.getLastMove();
        boolean revolution = gameContext.isRevolutionActive();
        boolean jback = gameContext.isJBackActive();
        
        // 場が空の場合、すべての有効な手が可能
        if (lastMove == null) {
            return generateAllPossibleMoves(hand);
        }
        
        // 場にカードがある場合、より強い手を探す
        List<Move> allMoves = generateAllPossibleMoves(hand);
        for (Move move : allMoves) {
            try {
                if (move.isStrongerThan(lastMove, revolution, jback)) {
                    legalMoves.add(move);
                }
            } catch (Exception e) {
                logger.debug("MCTS: Error comparing move {} with lastMove {}: {}", move, lastMove, e.getMessage());
            }
        }
        
        return legalMoves;
    }
    
    /**
     * 手札から可能なすべての手を生成
     */
    private List<Move> generateAllPossibleMoves(List<Card> hand) {
        List<Move> moves = new ArrayList<>();
        
        if (hand == null || hand.isEmpty()) {
            return moves;
        }
        
        // シングル
        for (Card card : hand) {
            try {
                moves.add(new Move(Collections.singletonList(card)));
            } catch (Exception e) {
                logger.trace("MCTS: Cannot create single from {}: {}", card, e.getMessage());
            }
        }
        
        // 同じランクでグループ化
        Map<Card.Rank, List<Card>> byRank = new HashMap<>();
        for (Card card : hand) {
            byRank.computeIfAbsent(card.getRank(), k -> new ArrayList<>()).add(card);
        }
        
        // ペア、トリプル、クアドラプル
        for (List<Card> cards : byRank.values()) {
            if (cards.size() >= 2) {
                // ペア（すべての組み合わせ）
                for (int i = 0; i < cards.size(); i++) {
                    for (int j = i + 1; j < cards.size(); j++) {
                        try {
                            moves.add(new Move(Arrays.asList(cards.get(i), cards.get(j))));
                        } catch (Exception e) {
                            logger.trace("MCTS: Cannot create pair: {}", e.getMessage());
                        }
                    }
                }
            }
            if (cards.size() >= 3) {
                // トリプル（すべての組み合わせ）
                for (int i = 0; i < cards.size(); i++) {
                    for (int j = i + 1; j < cards.size(); j++) {
                        for (int k = j + 1; k < cards.size(); k++) {
                            try {
                                moves.add(new Move(Arrays.asList(cards.get(i), cards.get(j), cards.get(k))));
                            } catch (Exception e) {
                                logger.trace("MCTS: Cannot create triple: {}", e.getMessage());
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
                    logger.trace("MCTS: Cannot create quad: {}", e.getMessage());
                }
            }
        }
        
        logger.debug("MCTS: Generated {} possible moves from hand of {} cards", moves.size(), hand.size());
        return moves;
    }

    /**
     * Select & Expand フェーズ
     */
    private MCTSNode selectAndExpand(MCTSNode root, SimulationContext context) {
        MCTSNode current = root;
        
        // Treeを下る
        while (!current.isLeaf() && !context.isGameFinished()) {
            current = current.selectBestChild(explorationConstant);
            
            if (current == null) {
                logger.error("MCTS: selectBestChild returned null!");
                break;
            }
            
            if (current.getMove() != null) {
                // 手を適用（パスでない場合）
                try {
                    simulationEngine.applyMove(context, current.getMove());
                } catch (Exception e) {
                    logger.error("MCTS: Error applying move {}: {}", current.getMove(), e.getMessage());
                    break;
                }
            } else {
                // パスの場合
                simulationEngine.applyPass(context);
            }
        }

        // Expand（葉ノードに子を追加）
        if (!context.isGameFinished() && current.getVisits() > 0) {
            List<Move> legalMoves = simulationEngine.getLegalMoves(context);
            
            logger.trace("MCTS: Expanding node, found {} legal moves", legalMoves.size());
            
            if (legalMoves.isEmpty()) {
                // パスのみ可能
                MCTSNode passNode = new MCTSNode(current, null);
                current.addChild(passNode);
                simulationEngine.applyPass(context);
                return passNode;
            } else {
                // 全ての合法手を子ノードとして追加
                for (Move move : legalMoves) {
                    MCTSNode child = new MCTSNode(current, move);
                    current.addChild(child);
                }
                
                // ランダムに1つ選んで進める
                MCTSNode selected = current.getChildren().get(random.nextInt(current.getChildren().size()));
                if (selected.getMove() != null) {
                    try {
                        simulationEngine.applyMove(context, selected.getMove());
                    } catch (Exception e) {
                        logger.error("MCTS: Error applying selected move {}: {}", selected.getMove(), e.getMessage());
                    }
                } else {
                    simulationEngine.applyPass(context);
                }
                return selected;
            }
        }

        return current;
    }

    /**
     * Simulate（プレイアウト）
     */
    private double simulate(SimulationContext context, String aiPlayerId) {
        SimulationContext simCopy = context.deepCopy();
        List<String> rankings = simulationEngine.playRandomPlayout(simCopy);
        
        // AIの順位を取得（1位 = 0, 2位 = 1, ... ）
        int aiRank = rankings.indexOf(aiPlayerId);
        int totalPlayers = rankings.size();
        
        // 順位をスコアに変換（1位 = 1. 0, 最下位 = 0.0）
        double score = 1.0 - ((double) aiRank / (totalPlayers - 1));
        
        return score;
    }

    /**
     * Determinization（相手の手札を推定した世界を作成）
     */
    private SimulationContext createDeterminizedWorld(GameEngine.GameContext gameContext, String aiPlayerId) {
        // 既知のカード
        List<Card> knownCards = new ArrayList<>();
        knownCards.addAll(gameContext.getPlayerHands().get(aiPlayerId)); // AI自身の手札
        knownCards.addAll(gameContext.getPlayedCardHistory()); // プレイ済みカード

        // 未知のカード（デッキ全体 - 既知のカード）
        List<Card> unknownCards = createFullDeck(gameContext);
        unknownCards.removeAll(knownCards);

        // シャッフル
        Collections.shuffle(unknownCards, random);

        // 他のプレイヤーに配る
        Map<String, List<Card>> newHands = new HashMap<>();
        newHands.put(aiPlayerId, new ArrayList<>(gameContext.getPlayerHands().get(aiPlayerId)));

        int cardIndex = 0;
        for (String playerId : gameContext.getPlayerOrder()) {
            if (playerId.equals(aiPlayerId)) continue;
            
            List<Card> originalHand = gameContext.getPlayerHands().get(playerId);
            int handSize = originalHand.size();
            
            List<Card> newHand = new ArrayList<>();
            for (int i = 0; i < handSize && cardIndex < unknownCards.size(); i++) {
                newHand.add(unknownCards.get(cardIndex++));
            }
            newHands.put(playerId, newHand);
        }

        // SimulationContextを作成
        SimulationContext simContext = new SimulationContext(
                gameContext.getRuleSet(),
                newHands,
                new ArrayList<>(gameContext.getPlayerOrder()),
                gameContext.getCurrentPlayerId()
        );

        // ゲーム状態をコピー
        if (gameContext.getLastMove() != null) {
            try {
                simContext.setLastMove(new Move(new ArrayList<>(gameContext.getLastMove().getCards())));
            } catch (Exception e) {
                logger.warn("MCTS: Could not copy last move: {}", e.getMessage());
            }
        }
        simContext.setLastPlayerId(gameContext.getLastPlayerId());
        simContext.setRevolutionActive(gameContext.isRevolutionActive());
        simContext.setJBackActive(gameContext.isJBackActive());
        simContext.setReverseActive(gameContext.isReverseActive());
        simContext.setSequenceActive(gameContext.isSequenceActive());
        // Note: consecutivePasses is initialized to 0 in SimulationContext constructor

        // 既に上がったプレイヤーを反映
        for (String playerId : gameContext.getFinishedPlayers()) {
            simContext.getFinishedPlayers().add(playerId);
        }

        logger.trace("MCTS: Created determinized world - AI hand size: {}, last move: {}", 
            newHands.get(aiPlayerId).size(), simContext.getLastMove());

        return simContext;
    }

    /**
     * フルデッキを作成
     */
    private List<Card> createFullDeck(GameEngine.GameContext gameContext) {
        List<Card> deck = new ArrayList<>();
        
        // 通常のカード52枚
        for (Card.Suit suit : Card.Suit.values()) {
            for (Card.Rank rank : Card.Rank.values()) {
                if (rank != Card.Rank.JOKER) {
                    deck.add(new Card(suit, rank));
                }
            }
        }

        // ジョーカー（RuleSetから枚数を取得）
        int jokerCount = 1; // デフォルト
        if (gameContext.getRuleSet() != null) {
            jokerCount = gameContext.getRuleSet().getJokerCount();
        }
        for (int i = 0; i < jokerCount; i++) {
            deck.add(new Card(Card.Suit.SPADES, Card.Rank.JOKER));
        }

        return deck;
    }
}