import java.util.*;
import java.util.stream.Collectors;

/**
 * Daihinmin AI Experiment Program
 * 
 * A standalone program to run AI vs AI games and collect detailed statistics.
 * 
 * Usage: javac DaihinminExperiment.java && java DaihinminExperiment <args>
 * 
 * Arguments:
 *   --players <n>        Number of players (3-5, default: 4)
 *   --games <n>          Number of games to run (default: 100)
 *   --seed <n>           Random seed for reproducibility (default: random)
 *   --ai <type>          AI type for all players: RANDOM or MCTS (default: MCTS)
 *   --ai1 <type>         AI type for player 1 (overrides --ai)
 *   --ai2 <type>         AI type for player 2 (overrides --ai)
 *   --ai3 <type>         AI type for player 3 (overrides --ai)
 *   --ai4 <type>         AI type for player 4 (overrides --ai)
 *   --ai5 <type>         AI type for player 5 (overrides --ai)
 *   --mcts-time <ms>     MCTS simulation time in ms (default: 500)
 *   --mcts-explore <d>   MCTS exploration constant (default: 1.41)
 *   --jokers <n>         Number of jokers (default: 1)
 *   --trials <n>         Number of independent trials to run (default: 1)
 *   --verbose            Enable verbose output
 *   --help               Show this help message
 * 
 * Example:
 *   java DaihinminExperiment --players 4 --games 1000 --seed 12345 --ai MCTS
 *   java DaihinminExperiment --players 4 --games 100 --ai1 MCTS --ai2 RANDOM --ai3 RANDOM --ai4 RANDOM
 *   java DaihinminExperiment --players 4 --games 100 --trials 10 --seed 10000 --ai1 MCTS --ai2 RANDOM --ai3 RANDOM --ai4 RANDOM
 */
public class DaihinminExperiment {
    
    public static void main(String[] args) {
        ExperimentConfig config = parseArgs(args);
        
        if (config == null) {
            printHelp();
            return;
        }
        
        System.out.println("=".repeat(80));
        System.out.println("DAIHINMIN AI EXPERIMENT");
        System.out.println("=".repeat(80));
        System.out.println("Configuration:");
        System.out.println("  Players: " + config.numPlayers);
        System.out.println("  Games: " + config.numGames);
        System.out.println("  Seed: " + config.seed);
        System.out.println("  Jokers: " + config.jokers);
        System.out.println("  MCTS Time: " + config.mctsTimeMs + "ms");
        System.out.println("  MCTS Exploration: " + config.mctsExploration);
        for (int i = 0; i < config.numPlayers; i++) {
            System.out.println("  Player " + (i + 1) + " AI: " + config.aiTypes[i]);
        }
        System.out.println("=".repeat(80));
        
        // Show statistical power analysis
        printStatisticalGuidance(config);
        
        System.out.println();
        
        ExperimentRunner runner = new ExperimentRunner(config);
        runner.run();
    }
    
    static void printStatisticalGuidance(ExperimentConfig config) {
        System.out.println("\nSTATISTICAL GUIDANCE:");
        System.out.println("-".repeat(80));
        
        double p = 1.0 / config.numPlayers;
        double se = Math.sqrt(p * (1 - p) / config.numGames);
        double marginOfError = 1.96 * se * 100; // 95% confidence interval
        
        System.out.printf("With %d games:\n", config.numGames);
        System.out.printf("  Expected win rate (random): %.2f%%\n", p * 100);
        System.out.printf("  Margin of error (95%% CI): ±%.2f%%\n", marginOfError);
        System.out.printf("  Results between %.2f%% - %.2f%% are statistically indistinguishable from random\n",
            p * 100 - marginOfError, p * 100 + marginOfError);
        
        System.out.println("\nRecommended game counts for different precision levels:");
        
        // Calculate required games for different margins of error
        int[] targetMargins = {2, 3, 5, 10};
        for (int margin : targetMargins) {
            double requiredSE = (margin / 100.0) / 1.96;
            int requiredGames = (int) Math.ceil(p * (1 - p) / (requiredSE * requiredSE));
            String status = config.numGames >= requiredGames ? "✓" : " ";
            System.out.printf("  %s ±%d%% precision: %d games\n", status, margin, requiredGames);
        }
        
        // Advice based on current settings
        if (marginOfError > 10) {
            System.out.println("\n⚠ WARNING: Sample size is small - results may have high variance!");
            System.out.println("  Recommendation: Use --games 300 or more for reliable comparisons");
        } else if (marginOfError > 5) {
            System.out.println("\n✓ Sample size is moderate - results are reasonably reliable");
            System.out.println("  For publication-quality results, consider --games 500+");
        } else {
            System.out.println("\n✓✓ Sample size is good - results should be statistically robust");
        }
        
        System.out.println("-".repeat(80));
    }
    
    static class ExperimentConfig {
        int numPlayers = 4;
        int numGames = 10;
        long seed = System.currentTimeMillis();
        AIType[] aiTypes;
        int mctsTimeMs = 500;
        double mctsExploration = 1.41;
        int jokers = 1;
        int trials = 1;
        boolean verbose = false;
        
        ExperimentConfig() {
            aiTypes = new AIType[5];
            Arrays.fill(aiTypes, AIType.MCTS);
        }
    }
    
    enum AIType {
        RANDOM, MCTS
    }
    
    static ExperimentConfig parseArgs(String[] args) {
        ExperimentConfig config = new ExperimentConfig();
        
        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "--help":
                    return null;
                case "--players":
                    config.numPlayers = Integer.parseInt(args[++i]);
                    break;
                case "--games":
                    config.numGames = Integer.parseInt(args[++i]);
                    break;
                case "--seed":
                    config.seed = Long.parseLong(args[++i]);
                    break;
                case "--ai":
                    AIType type = AIType.valueOf(args[++i]);
                    Arrays.fill(config.aiTypes, type);
                    break;
                case "--ai1":
                    config.aiTypes[0] = AIType.valueOf(args[++i]);
                    break;
                case "--ai2":
                    config.aiTypes[1] = AIType.valueOf(args[++i]);
                    break;
                case "--ai3":
                    config.aiTypes[2] = AIType.valueOf(args[++i]);
                    break;
                case "--ai4":
                    config.aiTypes[3] = AIType.valueOf(args[++i]);
                    break;
                case "--ai5":
                    config.aiTypes[4] = AIType.valueOf(args[++i]);
                    break;
                case "--mcts-time":
                    config.mctsTimeMs = Integer.parseInt(args[++i]);
                    break;
                case "--mcts-explore":
                    config.mctsExploration = Double.parseDouble(args[++i]);
                    break;
                case "--jokers":
                    config.jokers = Integer.parseInt(args[++i]);
                    break;
                case "--trials":
                    config.trials = Integer.parseInt(args[++i]);
                    break;
                case "--verbose":
                    config.verbose = true;
                    break;
            }
        }
        
        return config;
    }
    
    static void printHelp() {
        System.out.println("Daihinmin AI Experiment Program");
        System.out.println();
        System.out.println("Usage: java DaihinminExperiment [options]");
        System.out.println();
        System.out.println("Options:");
        System.out.println("  --players <n>        Number of players (3-5, default: 4)");
        System.out.println("  --games <n>          Number of games to run (default: 100)");
        System.out.println("  --seed <n>           Random seed for reproducibility (default: random)");
        System.out.println("  --ai <type>          AI type for all players: RANDOM or MCTS (default: MCTS)");
        System.out.println("  --ai1 <type>         AI type for player 1 (overrides --ai)");
        System.out.println("  --ai2 <type>         AI type for player 2 (overrides --ai)");
        System.out.println("  --ai3 <type>         AI type for player 3 (overrides --ai)");
        System.out.println("  --ai4 <type>         AI type for player 4 (overrides --ai)");
        System.out.println("  --ai5 <type>         AI type for player 5 (overrides --ai)");
        System.out.println("  --mcts-time <ms>     MCTS simulation time in ms (default: 500)");
        System.out.println("  --mcts-explore <d>   MCTS exploration constant (default: 1.41)");
        System.out.println("  --jokers <n>         Number of jokers (default: 1)");
        System.out.println("  --trials <n>         Number of independent trials to run (default: 1)");
        System.out.println("  --verbose            Enable verbose output");
        System.out.println("  --help               Show this help message");
        System.out.println();
        System.out.println("Examples:");
        System.out.println("  java DaihinminExperiment --players 4 --games 1000 --seed 12345 --ai MCTS");
        System.out.println("  java DaihinminExperiment --players 4 --games 100 --ai1 MCTS --ai2 RANDOM --ai3 RANDOM --ai4 RANDOM");
        System.out.println("  java DaihinminExperiment --players 4 --games 100 --trials 10 --seed 10000 --ai1 MCTS --ai2 RANDOM --ai3 RANDOM --ai4 RANDOM");
    }
    
    // ========================================================================
    // CARD CLASS
    // ========================================================================
    
    static class Card {
        enum Suit {
            SPADES("S"), HEARTS("H"), DIAMONDS("D"), CLUBS("C");
            final String code;
            Suit(String code) { this.code = code; }
            static Suit fromCode(String code) {
                for (Suit s : values()) if (s.code.equals(code)) return s;
                throw new IllegalArgumentException("Invalid suit: " + code);
            }
        }
        
        enum Rank {
            THREE(3, "3"), FOUR(4, "4"), FIVE(5, "5"), SIX(6, "6"),
            SEVEN(7, "7"), EIGHT(8, "8"), NINE(9, "9"), TEN(10, "T"),
            JACK(11, "J"), QUEEN(12, "Q"), KING(13, "K"), ACE(14, "A"),
            TWO(15, "2"), JOKER(16, "X");
            
            final int value;
            final String code;
            Rank(int value, String code) { this.value = value; this.code = code; }
            static Rank fromCode(String code) {
                for (Rank r : values()) if (r.code.equals(code)) return r;
                throw new IllegalArgumentException("Invalid rank: " + code);
            }
        }
        
        final Suit suit;
        final Rank rank;
        
        Card(Suit suit, Rank rank) {
            this.suit = suit;
            this.rank = rank;
        }
        
        @Override
        public String toString() {
            return rank == Rank.JOKER ? "JK" : rank.code + suit.code;
        }
        
        static Card fromString(String s) {
            if (s.equals("JK")) return new Card(null, Rank.JOKER);
            return new Card(Suit.fromCode(s.substring(s.length() - 1)), 
                          Rank.fromCode(s.substring(0, s.length() - 1)));
        }
        
        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof Card)) return false;
            Card c = (Card) o;
            if (rank == Rank.JOKER && c.rank == Rank.JOKER) return true;
            return suit == c.suit && rank == c.rank;
        }
        
        @Override
        public int hashCode() {
            return rank == Rank.JOKER ? rank.hashCode() : Objects.hash(suit, rank);
        }
    }
    
    // ========================================================================
    // MOVE CLASS
    // ========================================================================
    
    static class Move {
        enum Type { SINGLE, PAIR, TRIPLE, QUADRUPLE, SEQUENCE }
        
        final Type type;
        final List<Card> cards;
        final boolean isRevolution;
        
        Move(List<Card> cards) {
            this.cards = new ArrayList<>(cards);
            this.type = determineType(cards);
            this.isRevolution = (type == Type.QUADRUPLE) || 
                               (type == Type.SEQUENCE && cards.size() >= 4);
            this.cards.sort((a, b) -> Integer.compare(b.rank.value, a.rank.value));
        }
        
        Type determineType(List<Card> cards) {
            int n = cards.size();
            if (n == 1) return Type.SINGLE;
            
            long jokers = cards.stream().filter(c -> c.rank == Card.Rank.JOKER).count();
            List<Card> nonJokers = cards.stream()
                .filter(c -> c.rank != Card.Rank.JOKER)
                .collect(Collectors.toList());
            
            if (n >= 2 && n <= 4) {
                if (nonJokers.isEmpty() || 
                    nonJokers.stream().allMatch(c -> c.rank == nonJokers.get(0).rank)) {
                    if (n == 2) return Type.PAIR;
                    if (n == 3) return Type.TRIPLE;
                    if (n == 4) return Type.QUADRUPLE;
                }
            }
            
            if (isValidSequence(cards)) return Type.SEQUENCE;
            
            throw new IllegalArgumentException("Invalid card combination");
        }
        
        boolean isValidSequence(List<Card> cards) {
            if (cards.size() < 3) return false;
            
            long jokers = cards.stream().filter(c -> c.rank == Card.Rank.JOKER).count();
            List<Card> nonJokers = cards.stream()
                .filter(c -> c.rank != Card.Rank.JOKER)
                .collect(Collectors.toList());
            
            if (!nonJokers.isEmpty()) {
                Card.Suit suit = nonJokers.get(0).suit;
                for (Card c : nonJokers) {
                    if (c.suit != suit) return false;
                }
            }
            
            Set<Integer> nonRanks = nonJokers.stream()
                .map(c -> c.rank.value)
                .collect(Collectors.toSet());
            
            int minStart = 3;
            int maxStart = Card.Rank.TWO.value - (cards.size() - 1);
            
            for (int start = minStart; start <= maxStart; start++) {
                Set<Integer> window = new HashSet<>();
                for (int i = 0; i < cards.size(); i++) window.add(start + i);
                if (window.containsAll(nonRanks)) return true;
            }
            
            return false;
        }
        
        boolean isStrongerThan(Move other, boolean revolution, boolean jback) {
            if (other == null) return true;
            if (this.type != other.type || this.cards.size() != other.cards.size()) return false;
            
            int thisRank = getHighestRankValue();
            int otherRank = other.getHighestRankValue();
            boolean effectiveRev = jback ? !revolution : revolution;
            
            return effectiveRev ? thisRank < otherRank : thisRank > otherRank;
        }
        
        int getHighestRankValue() {
            long jokers = cards.stream().filter(c -> c.rank == Card.Rank.JOKER).count();
            List<Card> nonJokers = cards.stream()
                .filter(c -> c.rank != Card.Rank.JOKER)
                .collect(Collectors.toList());
            
            if (cards.size() == 1 && jokers == 1) return Card.Rank.JOKER.value;
            
            if (type != Type.SEQUENCE) {
                if (nonJokers.isEmpty()) return Card.Rank.TWO.value;
                return nonJokers.get(0).rank.value;
            }
            
            Set<Integer> nonRanks = nonJokers.stream()
                .map(c -> c.rank.value)
                .collect(Collectors.toSet());
            int bestEnd = 0;
            for (int start = 3; start <= Card.Rank.TWO.value - cards.size() + 1; start++) {
                Set<Integer> window = new HashSet<>();
                for (int i = 0; i < cards.size(); i++) window.add(start + i);
                if (window.containsAll(nonRanks)) {
                    bestEnd = Math.max(bestEnd, start + cards.size() - 1);
                }
            }
            
            return bestEnd > 0 ? bestEnd : Card.Rank.JOKER.value;
        }
        
        @Override
        public String toString() {
            return type + ":" + cards.stream()
                .map(Card::toString)
                .collect(Collectors.joining(","));
        }
    }
    
    // ========================================================================
    // GAME CONTEXT
    // ========================================================================
    
    static class GameContext {
        final int jokerCount;
        final Map<String, List<Card>> playerHands = new HashMap<>();
        final List<String> playerOrder = new ArrayList<>();
        final List<String> finishedPlayers = new ArrayList<>();
        String currentPlayerId;
        Move lastMove;
        String lastPlayerId;
        boolean revolution = false;
        boolean jback = false;
        boolean reverse = false;
        int consecutivePasses = 0;
        
        GameContext(int jokerCount) {
            this.jokerCount = jokerCount;
        }
        
        void clearField() {
            lastMove = null;
            lastPlayerId = null;
            consecutivePasses = 0;
        }
        
        boolean isGameFinished() {
            int remaining = 0;
            for (List<Card> hand : playerHands.values()) {
                if (!hand.isEmpty()) remaining++;
            }
            return remaining <= 1;
        }
        
        int getActivePlayers() {
            int count = 0;
            for (String pid : playerOrder) {
                if (!finishedPlayers.contains(pid) && !playerHands.get(pid).isEmpty()) {
                    count++;
                }
            }
            return count;
        }
    }
    
    // ========================================================================
    // GAME ENGINE
    // ========================================================================
    
    static class GameEngine {
        
        GameContext initializeGame(int numPlayers, int jokerCount, Random rng) {
            GameContext ctx = new GameContext(jokerCount);
            
            // Create deck
            List<Card> deck = new ArrayList<>();
            for (Card.Suit suit : Card.Suit.values()) {
                for (Card.Rank rank : Card.Rank.values()) {
                    if (rank != Card.Rank.JOKER) {
                        deck.add(new Card(suit, rank));
                    }
                }
            }
            for (int i = 0; i < jokerCount; i++) {
                deck.add(new Card(null, Card.Rank.JOKER));
            }
            
            Collections.shuffle(deck, rng);
            
            // Initialize player IDs and randomize seating order to eliminate positional bias
            List<String> playerIds = new ArrayList<>();
            for (int i = 0; i < numPlayers; i++) {
                playerIds.add("P" + (i + 1));
            }
            Collections.shuffle(playerIds, rng);  // Randomize seating order
            
            // Initialize hands with randomized order
            for (String pid : playerIds) {
                ctx.playerOrder.add(pid);
                ctx.playerHands.put(pid, new ArrayList<>());
            }
            
            // Deal cards
            for (int i = 0; i < deck.size(); i++) {
                String pid = ctx.playerOrder.get(i % numPlayers);
                ctx.playerHands.get(pid).add(deck.get(i));
            }
            
            // Sort hands
            for (List<Card> hand : ctx.playerHands.values()) {
                hand.sort((a, b) -> Integer.compare(b.rank.value, a.rank.value));
            }
            
            // Find player with Diamond 3
            Card d3 = new Card(Card.Suit.DIAMONDS, Card.Rank.THREE);
            for (Map.Entry<String, List<Card>> entry : ctx.playerHands.entrySet()) {
                if (entry.getValue().contains(d3)) {
                    ctx.currentPlayerId = entry.getKey();
                    break;
                }
            }
            if (ctx.currentPlayerId == null) {
                ctx.currentPlayerId = ctx.playerOrder.get(0);
            }
            
            return ctx;
        }
        
        boolean isLegalMove(Move move, GameContext ctx) {
            if (move == null) return false;
            
            List<Card> hand = ctx.playerHands.get(ctx.currentPlayerId);
            if (!hand.containsAll(move.cards)) return false;
            
            if (ctx.lastMove == null) return true;
            
            return move.isStrongerThan(ctx.lastMove, ctx.revolution, ctx.jback);
        }
        
        void applyMove(Move move, GameContext ctx) {
            String pid = ctx.currentPlayerId;
            List<Card> hand = ctx.playerHands.get(pid);
            
            hand.removeAll(move.cards);
            ctx.lastMove = move;
            ctx.lastPlayerId = pid;
            ctx.consecutivePasses = 0;
            
            // Basic revolution rule
            if (move.isRevolution) {
                ctx.revolution = !ctx.revolution;
            }
            
            // Check if player finished
            if (hand.isEmpty()) {
                ctx.finishedPlayers.add(pid);
                if (ctx.getActivePlayers() > 1) {
                    ctx.clearField();
                }
            }
            
            advanceTurn(ctx);
        }
        
        void applyPass(GameContext ctx) {
            ctx.consecutivePasses++;
            
            if (ctx.consecutivePasses >= ctx.getActivePlayers() - 1) {
                ctx.clearField();
            }
            
            advanceTurn(ctx);
        }
        
        void advanceTurn(GameContext ctx) {
            int currentIdx = ctx.playerOrder.indexOf(ctx.currentPlayerId);
            int direction = ctx.reverse ? -1 : 1;
            
            for (int i = 1; i <= ctx.playerOrder.size(); i++) {
                int nextIdx = (currentIdx + i * direction + ctx.playerOrder.size()) % ctx.playerOrder.size();
                String nextPid = ctx.playerOrder.get(nextIdx);
                
                if (!ctx.finishedPlayers.contains(nextPid) && !ctx.playerHands.get(nextPid).isEmpty()) {
                    ctx.currentPlayerId = nextPid;
                    return;
                }
            }
        }
        
        List<String> getRankings(GameContext ctx) {
            List<String> rankings = new ArrayList<>(ctx.finishedPlayers);
            for (String pid : ctx.playerOrder) {
                if (!rankings.contains(pid)) {
                    rankings.add(pid);
                }
            }
            return rankings;
        }
    }
    
    // ========================================================================
    // AI AGENT
    // ========================================================================
    
    static class AIAgent {
        final AIType type;
        final Random rng;
        final int mctsTimeMs;
        final double mctsExploration;
        
        AIAgent(AIType type, Random rng, int mctsTimeMs, double mctsExploration) {
            this.type = type;
            this.rng = rng;
            this.mctsTimeMs = mctsTimeMs;
            this.mctsExploration = mctsExploration;
        }
        
        Move findBestMove(GameContext ctx, String playerId) {
            if (type == AIType.RANDOM) {
                return findBestMoveRandom(ctx, playerId);
            } else {
                return findBestMoveMCTS(ctx, playerId);
            }
        }
        
        Move findBestMoveRandom(GameContext ctx, String playerId) {
            List<Card> hand = ctx.playerHands.get(playerId);
            if (hand == null || hand.isEmpty()) return null;
            
            List<Move> validMoves = generateAllValidMoves(hand);
            if (validMoves.isEmpty()) return null;
            
            boolean effectiveRev = ctx.jback ? !ctx.revolution : ctx.revolution;
            
            if (ctx.lastMove == null) {
                // Pick weakest card
                return validMoves.stream()
                    .filter(m -> m.type == Move.Type.SINGLE)
                    .min((m1, m2) -> {
                        int r1 = m1.getHighestRankValue();
                        int r2 = m2.getHighestRankValue();
                        return effectiveRev ? Integer.compare(r2, r1) : Integer.compare(r1, r2);
                    })
                    .orElse(validMoves.get(0));
            }
            
            // Filter legal moves
            List<Move> legalMoves = validMoves.stream()
                .filter(m -> m.isStrongerThan(ctx.lastMove, ctx.revolution, ctx.jback))
                .collect(Collectors.toList());
            
            if (legalMoves.isEmpty()) return null;
            
            // Pick weakest legal move
            return legalMoves.stream()
                .min((m1, m2) -> {
                    int r1 = m1.getHighestRankValue();
                    int r2 = m2.getHighestRankValue();
                    return effectiveRev ? Integer.compare(r2, r1) : Integer.compare(r1, r2);
                })
                .orElse(null);
        }
        
        Move findBestMoveMCTS(GameContext ctx, String playerId) {
            List<Move> legalMoves = generateLegalMoves(ctx, playerId);
            if (legalMoves.isEmpty()) return null;
            if (legalMoves.size() == 1) return legalMoves.get(0);
            
            MCTSNode root = new MCTSNode(null, null);
            long endTime = System.currentTimeMillis() + mctsTimeMs;
            int simCount = 0;
            
            while (System.currentTimeMillis() < endTime && simCount < 5000) {
                try {
                    SimContext world = createDeterminizedWorld(ctx, playerId);
                    MCTSNode leaf = selectAndExpand(root, world);
                    double result = simulate(world, playerId);
                    leaf.backpropagate(result);
                    simCount++;
                } catch (Exception e) {
                    // Continue on errors
                }
            }
            
            MCTSNode best = root.getMostVisitedChild();
            if (best != null && best.move != null) {
                return best.move;
            }
            
            return legalMoves.get(rng.nextInt(legalMoves.size()));
        }
        
        List<Move> generateLegalMoves(GameContext ctx, String playerId) {
            List<Card> hand = ctx.playerHands.get(playerId);
            List<Move> allMoves = generateAllValidMoves(hand);
            
            if (ctx.lastMove == null) return allMoves;
            
            return allMoves.stream()
                .filter(m -> m.isStrongerThan(ctx.lastMove, ctx.revolution, ctx.jback))
                .collect(Collectors.toList());
        }
        
        List<Move> generateAllValidMoves(List<Card> hand) {
            List<Move> moves = new ArrayList<>();
            if (hand == null || hand.isEmpty()) return moves;
            
            // Singles
            for (Card card : hand) {
                try {
                    moves.add(new Move(Collections.singletonList(card)));
                } catch (Exception e) {}
            }
            
            // Group by rank
            Map<Card.Rank, List<Card>> byRank = hand.stream()
                .collect(Collectors.groupingBy(c -> c.rank));
            
            for (List<Card> cards : byRank.values()) {
                if (cards.size() >= 2) {
                    // Pairs
                    for (int i = 0; i < cards.size(); i++) {
                        for (int j = i + 1; j < cards.size(); j++) {
                            try {
                                moves.add(new Move(Arrays.asList(cards.get(i), cards.get(j))));
                            } catch (Exception e) {}
                        }
                    }
                }
                if (cards.size() >= 3) {
                    // Triples
                    for (int i = 0; i < cards.size(); i++) {
                        for (int j = i + 1; j < cards.size(); j++) {
                            for (int k = j + 1; k < cards.size(); k++) {
                                try {
                                    moves.add(new Move(Arrays.asList(cards.get(i), cards.get(j), cards.get(k))));
                                } catch (Exception e) {}
                            }
                        }
                    }
                }
                if (cards.size() >= 4) {
                    // Quadruples
                    try {
                        moves.add(new Move(new ArrayList<>(cards)));
                    } catch (Exception e) {}
                }
            }
            
            return moves;
        }
        
        // MCTS helper methods
        
        SimContext createDeterminizedWorld(GameContext ctx, String aiPlayerId) {
            List<Card> knownCards = new ArrayList<>(ctx.playerHands.get(aiPlayerId));
            
            List<Card> deck = new ArrayList<>();
            for (Card.Suit suit : Card.Suit.values()) {
                for (Card.Rank rank : Card.Rank.values()) {
                    if (rank != Card.Rank.JOKER) {
                        deck.add(new Card(suit, rank));
                    }
                }
            }
            for (int i = 0; i < ctx.jokerCount; i++) {
                deck.add(new Card(null, Card.Rank.JOKER));
            }
            
            deck.removeAll(knownCards);
            Collections.shuffle(deck, rng);
            
            Map<String, List<Card>> newHands = new HashMap<>();
            newHands.put(aiPlayerId, new ArrayList<>(ctx.playerHands.get(aiPlayerId)));
            
            int cardIdx = 0;
            for (String pid : ctx.playerOrder) {
                if (pid.equals(aiPlayerId)) continue;
                int handSize = ctx.playerHands.get(pid).size();
                List<Card> newHand = new ArrayList<>();
                for (int i = 0; i < handSize && cardIdx < deck.size(); i++) {
                    newHand.add(deck.get(cardIdx++));
                }
                newHands.put(pid, newHand);
            }
            
            SimContext sim = new SimContext(newHands, new ArrayList<>(ctx.playerOrder), ctx.currentPlayerId);
            if (ctx.lastMove != null) {
                try {
                    sim.lastMove = new Move(new ArrayList<>(ctx.lastMove.cards));
                } catch (Exception e) {}
            }
            sim.lastPlayerId = ctx.lastPlayerId;
            sim.revolution = ctx.revolution;
            sim.jback = ctx.jback;
            sim.reverse = ctx.reverse;
            sim.finishedPlayers.addAll(ctx.finishedPlayers);
            
            return sim;
        }
        
        MCTSNode selectAndExpand(MCTSNode root, SimContext sim) {
            MCTSNode current = root;
            
            while (!current.isLeaf() && !sim.isGameFinished()) {
                current = current.selectBestChild(mctsExploration);
                if (current.move != null) {
                    applyMoveToSim(sim, current.move);
                } else {
                    applyPassToSim(sim);
                }
            }
            
            if (!sim.isGameFinished() && current.visits > 0) {
                List<Move> legalMoves = generateLegalMovesForSim(sim);
                
                if (legalMoves.isEmpty()) {
                    MCTSNode passNode = new MCTSNode(current, null);
                    current.addChild(passNode);
                    applyPassToSim(sim);
                    return passNode;
                } else {
                    for (Move move : legalMoves) {
                        current.addChild(new MCTSNode(current, move));
                    }
                    MCTSNode selected = current.children.get(rng.nextInt(current.children.size()));
                    if (selected.move != null) {
                        applyMoveToSim(sim, selected.move);
                    } else {
                        applyPassToSim(sim);
                    }
                    return selected;
                }
            }
            
            return current;
        }
        
        double simulate(SimContext sim, String aiPlayerId) {
            SimContext copy = sim.copy();
            
            int maxTurns = 500;
            int turns = 0;
            
            while (!copy.isGameFinished() && turns < maxTurns) {
                List<Move> moves = generateLegalMovesForSim(copy);
                if (moves.isEmpty()) {
                    applyPassToSim(copy);
                } else {
                    applyMoveToSim(copy, moves.get(rng.nextInt(moves.size())));
                }
                turns++;
            }
            
            List<String> rankings = copy.getRankings();
            int aiRank = rankings.indexOf(aiPlayerId);
            return 1.0 - ((double) aiRank / (rankings.size() - 1));
        }
        
        List<Move> generateLegalMovesForSim(SimContext sim) {
            List<Card> hand = sim.playerHands.get(sim.currentPlayerId);
            List<Move> allMoves = generateAllValidMoves(hand);
            
            if (sim.lastMove == null) return allMoves;
            
            return allMoves.stream()
                .filter(m -> m.isStrongerThan(sim.lastMove, sim.revolution, sim.jback))
                .collect(Collectors.toList());
        }
        
        void applyMoveToSim(SimContext sim, Move move) {
            String pid = sim.currentPlayerId;
            List<Card> hand = sim.playerHands.get(pid);
            
            hand.removeAll(move.cards);
            sim.lastMove = move;
            sim.lastPlayerId = pid;
            sim.consecutivePasses = 0;
            
            if (move.isRevolution) {
                sim.revolution = !sim.revolution;
            }
            
            if (hand.isEmpty()) {
                sim.finishedPlayers.add(pid);
                if (sim.getActivePlayers() > 1) {
                    sim.clearField();
                }
            }
            
            sim.advanceTurn();
        }
        
        void applyPassToSim(SimContext sim) {
            sim.consecutivePasses++;
            if (sim.consecutivePasses >= sim.getActivePlayers() - 1) {
                sim.clearField();
            }
            sim.advanceTurn();
        }
    }
    
    // ========================================================================
    // MCTS NODE
    // ========================================================================
    
    static class MCTSNode {
        final MCTSNode parent;
        final Move move;
        final List<MCTSNode> children = new ArrayList<>();
        int visits = 0;
        double wins = 0;
        
        MCTSNode(MCTSNode parent, Move move) {
            this.parent = parent;
            this.move = move;
        }
        
        void addChild(MCTSNode child) {
            children.add(child);
        }
        
        boolean isLeaf() {
            return children.isEmpty();
        }
        
        MCTSNode selectBestChild(double explorationConstant) {
            return children.stream()
                .max(Comparator.comparingDouble(c -> c.ucb1(explorationConstant)))
                .orElse(null);
        }
        
        double ucb1(double c) {
            if (visits == 0) return Double.MAX_VALUE;
            return (wins / visits) + c * Math.sqrt(Math.log(parent.visits) / visits);
        }
        
        void backpropagate(double result) {
            visits++;
            wins += result;
            if (parent != null) {
                parent.backpropagate(result);
            }
        }
        
        MCTSNode getMostVisitedChild() {
            return children.stream()
                .max(Comparator.comparingInt(c -> c.visits))
                .orElse(null);
        }
    }
    
    // ========================================================================
    // SIMULATION CONTEXT
    // ========================================================================
    
    static class SimContext {
        final Map<String, List<Card>> playerHands;
        final List<String> playerOrder;
        final List<String> finishedPlayers = new ArrayList<>();
        String currentPlayerId;
        Move lastMove;
        String lastPlayerId;
        int consecutivePasses = 0;
        boolean revolution = false;
        boolean jback = false;
        boolean reverse = false;
        
        SimContext(Map<String, List<Card>> hands, List<String> order, String current) {
            this.playerHands = new HashMap<>();
            for (Map.Entry<String, List<Card>> e : hands.entrySet()) {
                this.playerHands.put(e.getKey(), new ArrayList<>(e.getValue()));
            }
            this.playerOrder = new ArrayList<>(order);
            this.currentPlayerId = current;
        }
        
        SimContext copy() {
            SimContext c = new SimContext(playerHands, playerOrder, currentPlayerId);
            c.finishedPlayers.addAll(finishedPlayers);
            c.lastMove = lastMove;
            c.lastPlayerId = lastPlayerId;
            c.consecutivePasses = consecutivePasses;
            c.revolution = revolution;
            c.jback = jback;
            c.reverse = reverse;
            return c;
        }
        
        boolean isGameFinished() {
            int remaining = 0;
            for (List<Card> hand : playerHands.values()) {
                if (!hand.isEmpty()) remaining++;
            }
            return remaining <= 1;
        }
        
        List<String> getRankings() {
            List<String> rankings = new ArrayList<>(finishedPlayers);
            for (String pid : playerOrder) {
                if (!rankings.contains(pid)) rankings.add(pid);
            }
            return rankings;
        }
        
        int getActivePlayers() {
            int count = 0;
            for (String pid : playerOrder) {
                if (!finishedPlayers.contains(pid) && !playerHands.get(pid).isEmpty()) {
                    count++;
                }
            }
            return count;
        }
        
        void clearField() {
            lastMove = null;
            lastPlayerId = null;
            consecutivePasses = 0;
        }
        
        void advanceTurn() {
            int idx = playerOrder.indexOf(currentPlayerId);
            int dir = reverse ? -1 : 1;
            
            for (int i = 1; i <= playerOrder.size(); i++) {
                int nextIdx = (idx + i * dir + playerOrder.size()) % playerOrder.size();
                String nextPid = playerOrder.get(nextIdx);
                
                if (!finishedPlayers.contains(nextPid) && !playerHands.get(nextPid).isEmpty()) {
                    currentPlayerId = nextPid;
                    return;
                }
            }
        }
    }
    
    // ========================================================================
    // EXPERIMENT RUNNER
    // ========================================================================
    
    static class ExperimentRunner {
        final ExperimentConfig config;
        final GameEngine engine = new GameEngine();
        final Map<String, Integer> wins = new HashMap<>();
        final Map<String, Integer> totalRanks = new HashMap<>();
        final Map<String, List<Integer>> rankHistory = new HashMap<>();
        
        ExperimentRunner(ExperimentConfig config) {
            this.config = config;
            for (int i = 0; i < config.numPlayers; i++) {
                String pid = "P" + (i + 1);
                wins.put(pid, 0);
                totalRanks.put(pid, 0);
                rankHistory.put(pid, new ArrayList<>());
            }
        }
        
        void run() {
            if (config.trials > 1) {
                runMultipleTrials();
            } else {
                runSingleTrial();
            }
        }
        
        void runSingleTrial() {
            Random rng = new Random(config.seed);
            long startTime = System.currentTimeMillis();
            
            for (int game = 1; game <= config.numGames; game++) {
                runGame(game, rng, startTime);
            }
            
            System.out.println();
            printFinalStatistics();
        }
        
        void runMultipleTrials() {
            System.out.println("Running " + config.trials + " independent trials...");
            System.out.println();
            
            Map<String, List<Double>> trialWinRates = new HashMap<>();
            Map<String, List<Double>> trialAvgRanks = new HashMap<>();
            for (int i = 0; i < config.numPlayers; i++) {
                String pid = "P" + (i + 1);
                trialWinRates.put(pid, new ArrayList<>());
                trialAvgRanks.put(pid, new ArrayList<>());
            }
            
            for (int trial = 1; trial <= config.trials; trial++) {
                long trialSeed = config.seed + trial;
                System.out.println("=".repeat(80));
                System.out.println("TRIAL " + trial + "/" + config.trials + " (Seed: " + trialSeed + ")");
                System.out.println("=".repeat(80));
                
                // Reset statistics for this trial
                for (int i = 0; i < config.numPlayers; i++) {
                    String pid = "P" + (i + 1);
                    wins.put(pid, 0);
                    totalRanks.put(pid, 0);
                    rankHistory.get(pid).clear();
                }
                
                Random rng = new Random(trialSeed);
                long startTime = System.currentTimeMillis();
                
                for (int game = 1; game <= config.numGames; game++) {
                    runGame(game, rng, startTime);
                }
                
                // Record trial results
                System.out.println("\nTrial " + trial + " Results:");
                System.out.println("-".repeat(80));
                for (int i = 0; i < config.numPlayers; i++) {
                    String pid = "P" + (i + 1);
                    double winRate = (wins.get(pid) * 100.0) / config.numGames;
                    double avgRank = totalRanks.get(pid) / (double) config.numGames;
                    trialWinRates.get(pid).add(winRate);
                    trialAvgRanks.get(pid).add(avgRank);
                    System.out.printf("%-4s (%6s): %.2f%% wins | Avg Rank: %.3f\n",
                        pid, config.aiTypes[i], winRate, avgRank);
                }
                System.out.println();
            }
            
            // Print aggregate statistics
            printAggregateStatistics(trialWinRates, trialAvgRanks);
        }
        
        void printAggregateStatistics(Map<String, List<Double>> trialWinRates, 
                                      Map<String, List<Double>> trialAvgRanks) {
            System.out.println("\n" + "=".repeat(80));
            System.out.println("AGGREGATE STATISTICS ACROSS " + config.trials + " TRIALS");
            System.out.println("=".repeat(80));
            System.out.println();
            
            for (int i = 0; i < config.numPlayers; i++) {
                String pid = "P" + (i + 1);
                List<Double> winRates = trialWinRates.get(pid);
                List<Double> avgRanks = trialAvgRanks.get(pid);
                
                double meanWinRate = winRates.stream().mapToDouble(Double::doubleValue).average().orElse(0);
                double stdWinRate = calculateStdDev(winRates, meanWinRate);
                double meanAvgRank = avgRanks.stream().mapToDouble(Double::doubleValue).average().orElse(0);
                double stdAvgRank = calculateStdDev(avgRanks, meanAvgRank);
                
                System.out.printf("%-4s (%6s):\n", pid, config.aiTypes[i]);
                System.out.printf("  Win Rate:   %.2f%% ± %.2f%% (std dev)\n", meanWinRate, stdWinRate);
                System.out.printf("  Avg Rank:   %.3f ± %.3f (std dev)\n", meanAvgRank, stdAvgRank);
                System.out.printf("  Range:      [%.2f%% - %.2f%%]\n", 
                    winRates.stream().mapToDouble(Double::doubleValue).min().orElse(0),
                    winRates.stream().mapToDouble(Double::doubleValue).max().orElse(0));
                System.out.println();
            }
            
            System.out.println("=".repeat(80));
            System.out.println("Expected win rate (uniform random): " + String.format("%.2f%%", 100.0 / config.numPlayers));
            System.out.println("Total games played: " + (config.trials * config.numGames));
            
            // Calculate expected standard error for reference
            double p = 1.0 / config.numPlayers;
            double expectedStdError = Math.sqrt(p * (1 - p) / config.numGames) * 100;
            System.out.println("\nStatistical Note:");
            System.out.println("  Expected standard error per trial: ±" + String.format("%.2f%%", expectedStdError));
            System.out.println("  (With " + config.numGames + " games, win rates can naturally vary by this much due to chance)");
            System.out.println("  Use --trials option to run multiple independent trials and see average performance");
            System.out.println("=".repeat(80));
        }
        
        double calculateStdDev(List<Double> values, double mean) {
            if (values.size() <= 1) return 0;
            double sumSquaredDiff = 0;
            for (double val : values) {
                sumSquaredDiff += Math.pow(val - mean, 2);
            }
            return Math.sqrt(sumSquaredDiff / (values.size() - 1));
        }
        
        void runGame(int gameNum, Random rng, long experimentStartTime) {
            GameContext ctx = engine.initializeGame(config.numPlayers, config.jokers, rng);
            
            // Give each AI agent its own Random instance with hash-based seeding
            // to ensure all RANDOM AIs have truly independent and unbiased seeds
            Map<String, AIAgent> agents = new HashMap<>();
            for (int i = 0; i < config.numPlayers; i++) {
                String pid = "P" + (i + 1);
                // Use hash-based seed combining game number and player index
                // This prevents sequential bias where P2, P3, P4 always get correlated seeds
                long agentSeed = mixSeed(config.seed, gameNum, i);
                Random agentRng = new Random(agentSeed);
                agents.put(pid, new AIAgent(config.aiTypes[i], agentRng, config.mctsTimeMs, config.mctsExploration));
            }
            
            int turnCount = 0;
            int maxTurns = 10000;
            
            while (!ctx.isGameFinished() && turnCount < maxTurns) {
                String pid = ctx.currentPlayerId;
                AIAgent agent = agents.get(pid);
                
                Move move = agent.findBestMove(ctx, pid);
                
                if (move == null || !engine.isLegalMove(move, ctx)) {
                    engine.applyPass(ctx);
                } else {
                    engine.applyMove(move, ctx);
                }
                
                turnCount++;
            }
            
            List<String> rankings = engine.getRankings(ctx);
            
            // Update statistics
            for (int i = 0; i < rankings.size(); i++) {
                String pid = rankings.get(i);
                int rank = i + 1;
                totalRanks.put(pid, totalRanks.get(pid) + rank);
                rankHistory.get(pid).add(rank);
                if (rank == 1) {
                    wins.put(pid, wins.get(pid) + 1);
                }
            }
            
            // Print game result immediately
            printGameResult(gameNum, rankings, turnCount, System.currentTimeMillis() - 0);
            
            if (config.verbose) {
                System.out.println("  (verbose) Turns: " + turnCount);
            }
        }
        
        void printGameResult(int game, List<String> rankings, int turnCount, long timestamp) {
            System.out.println("\n" + "-".repeat(80));
            System.out.println("Game " + game + "/" + config.numGames);
            System.out.println("  Result: " + String.join(" > ", rankings) + " (Turns: " + turnCount + ")");
            System.out.println("  Cumulative Statistics:");
            System.out.println("-".repeat(80));
            
            // Print current standings with rank distribution
            for (int i = 0; i < config.numPlayers; i++) {
                String pid = "P" + (i + 1);
                double winRate = (wins.get(pid) * 100.0) / game;
                double avgRank = totalRanks.get(pid) / (double) game;
                
                System.out.printf("%-4s (%6s): %3d wins (%5.2f%%) | Avg: %.3f | ", 
                    pid, config.aiTypes[i], wins.get(pid), winRate, avgRank);
                
                // Show rank distribution
                Map<Integer, Integer> rankDist = new HashMap<>();
                for (int rank : rankHistory.get(pid)) {
                    rankDist.put(rank, rankDist.getOrDefault(rank, 0) + 1);
                }
                System.out.print("Ranks[");
                for (int rank = 1; rank <= config.numPlayers; rank++) {
                    int count = rankDist.getOrDefault(rank, 0);
                    System.out.printf("#%d:%2d ", rank, count);
                }
                System.out.println("]");
            }
        }
        
        void printFinalStatistics() {
            System.out.println("\n" + "=".repeat(80));
            System.out.println("FINAL STATISTICS");
            System.out.println("=".repeat(80));
            System.out.println();
            
            System.out.println("OVERALL RESULTS:");
            System.out.println("=".repeat(80));
            
            // Calculate expected standard error
            double p = 1.0 / config.numPlayers;
            double expectedStdError = Math.sqrt(p * (1 - p) / config.numGames) * 100;
            
            for (int i = 0; i < config.numPlayers; i++) {
                String pid = "P" + (i + 1);
                double winRate = (wins.get(pid) * 100.0) / config.numGames;
                double avgRank = totalRanks.get(pid) / (double) config.numGames;
                
                System.out.printf("%-4s (%6s):\n", pid, config.aiTypes[i]);
                System.out.printf("  Wins: %d / %d (%.2f%%)\n", wins.get(pid), config.numGames, winRate);
                System.out.printf("  Average Rank: %.3f\n", avgRank);
                
                // Calculate rank distribution
                Map<Integer, Integer> rankDist = new HashMap<>();
                for (int rank : rankHistory.get(pid)) {
                    rankDist.put(rank, rankDist.getOrDefault(rank, 0) + 1);
                }
                
                System.out.print("  Rank Distribution: ");
                for (int rank = 1; rank <= config.numPlayers; rank++) {
                    int count = rankDist.getOrDefault(rank, 0);
                    double pct = (count * 100.0) / config.numGames;
                    System.out.printf("#%d:%3d (%5.1f%%)  ", rank, count, pct);
                }
                System.out.println();
                
                // Visual bar chart for rank distribution
                System.out.print("  Visual:            ");
                int maxBarLength = 40;
                for (int rank = 1; rank <= config.numPlayers; rank++) {
                    int count = rankDist.getOrDefault(rank, 0);
                    int barLength = (int) Math.round((count * maxBarLength) / (double) config.numGames);
                    System.out.print("#" + rank + ":");
                    System.out.print("█".repeat(barLength));
                    System.out.print(" ".repeat(maxBarLength - barLength));
                    System.out.print("  ");
                }
                System.out.println();
                System.out.println();
            }
            
            System.out.println("=".repeat(80));
            
            // Statistical analysis
            System.out.println("\nSTATISTICAL ANALYSIS:");
            System.out.println("-".repeat(80));
            
            // Find best and worst performers
            String bestPlayer = null;
            double bestWinRate = -1;
            String worstPlayer = null;
            double worstWinRate = 101;
            
            for (int i = 0; i < config.numPlayers; i++) {
                String pid = "P" + (i + 1);
                double winRate = (wins.get(pid) * 100.0) / config.numGames;
                
                if (winRate > bestWinRate) {
                    bestWinRate = winRate;
                    bestPlayer = pid;
                }
                if (winRate < worstWinRate) {
                    worstWinRate = winRate;
                    worstPlayer = pid;
                }
            }
            
            System.out.printf("Best Performer:  %s (%s) with %.2f%% win rate\n", 
                bestPlayer, config.aiTypes[Integer.parseInt(bestPlayer.substring(1)) - 1], bestWinRate);
            System.out.printf("Worst Performer: %s (%s) with %.2f%% win rate\n", 
                worstPlayer, config.aiTypes[Integer.parseInt(worstPlayer.substring(1)) - 1], worstWinRate);
            
            // Expected win rate for random distribution
            double expectedWinRate = 100.0 / config.numPlayers;
            System.out.printf("\nExpected win rate (random): %.2f%%\n", expectedWinRate);
            
            System.out.println("\nDeviation from expected:");
            for (int i = 0; i < config.numPlayers; i++) {
                String pid = "P" + (i + 1);
                double winRate = (wins.get(pid) * 100.0) / config.numGames;
                double deviation = winRate - expectedWinRate;
                System.out.printf("  %s: %+.2f%%\n", pid, deviation);
            }
            
            // Show statistical note
            System.out.println("\nStatistical Interpretation:");
            System.out.println("  Standard error: ±" + String.format("%.2f%%", expectedStdError));
            System.out.println("  95% Confidence interval: ±" + String.format("%.2f%%", 2 * expectedStdError));
            System.out.println("  (Results can vary by this much due to random chance alone)");
            
            // Calculate if we can detect improvement over random
            double minDetectableImprovement = 2 * expectedStdError;
            System.out.println("\n  To confidently detect that an AI is better than random:");
            System.out.println("    - It needs to win at least " + 
                String.format("%.1f%%", expectedWinRate + minDetectableImprovement) + " of games");
            System.out.println("    - Differences smaller than ±" + 
                String.format("%.1f%%", minDetectableImprovement) + " could be due to luck");
            
            if (config.numGames < 300) {
                System.out.println("\n  ⚠ RECOMMENDATION: Use --games 300+ for more reliable results");
                System.out.println("     Current sample size may show high variance between runs");
            }
            System.out.println("\n  For detailed analysis across multiple seeds, use: --trials <n>");
            
            System.out.println("\n" + "=".repeat(80));
        }
        
        /**
         * Mix seed using hash-based approach to create independent seeds
         * This prevents bias from sequential Random.nextLong() calls
         */
        long mixSeed(long baseSeed, int gameNum, int playerIndex) {
            // Use a simple but effective mixing function
            long seed = baseSeed;
            seed ^= (gameNum * 0x9e3779b97f4a7c15L);  // Golden ratio constant
            seed ^= (playerIndex * 0x85ebca6b);       // Another mixing constant
            seed ^= (seed >>> 33);
            seed *= 0xff51afd7ed558ccdL;
            seed ^= (seed >>> 33);
            seed *= 0xc4ceb9fe1a85ec53L;
            seed ^= (seed >>> 33);
            return seed;
        }
    }
}