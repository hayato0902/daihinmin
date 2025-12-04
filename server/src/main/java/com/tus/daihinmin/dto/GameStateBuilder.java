package com.tus.daihinmin.dto;

import com.tus.daihinmin.engine.Card;
import com.tus.daihinmin.engine.Move;
import com.tus.daihinmin.engine.GameEngine.GameContext;
import com.tus.daihinmin.engine.GameEngine.GameResult;
import com.tus.daihinmin.dto.GameStateMessage.*;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * GameContextからGameStateMessageを構築するビルダークラス
 */
public class GameStateBuilder {
    
    private static final Logger logger = LoggerFactory.getLogger(GameStateBuilder.class);
    
    private final GameContext context;
    private final String targetPlayerId;
    private final Map<String, String> playerNames;
    private final Map<String, Boolean> cpuPlayers;
    private GameResult result;
    
    private GameStateBuilder(GameContext context, String targetPlayerId, 
                            Map<String, String> playerNames, Map<String, Boolean> cpuPlayers) {
        this.context = context;
        this.targetPlayerId = targetPlayerId;
        this.playerNames = playerNames;
        this.cpuPlayers = cpuPlayers;
    }
    
    /**
     * ビルダーを作成
     */
    public static GameStateBuilder create(GameContext context, String targetPlayerId,
                                         Map<String, String> playerNames, Map<String, Boolean> cpuPlayers) {
        return new GameStateBuilder(context, targetPlayerId, playerNames, cpuPlayers);
    }
    
    /**
     * GameResultを設定
     */
    public GameStateBuilder withResult(GameResult result) {
        this.result = result;
        return this;
    }
    
    /**
     * GameStateMessageを構築
     */
    public GameStateMessage build() {
        GameStateMessage message = new GameStateMessage();
        message.setRule(context.getRule()); // ← ここでルールをセット

        
        // 自分の手札を設定
        List<String> myCards = buildMyHand();
        message.setMyHand(myCards);
        
        // 場の情報を設定
        message.setField(buildField());
        message.setFieldHistory(buildFieldHistory());
        
        // ゲームステータスを設定
        message.setGameStatus(buildGameStatus());
        
        // プレイヤー情報を設定
        message.setPlayers(buildPlayers());
        
        // イベント情報を設定
        message.setEvents(buildEvents());

        // 7渡し情報を設定
        message.setSevenPass(buildSevenPassInfo(myCards));
        
        // ゲーム終了情報を設定
        message.setGameFinished(context.isGameFinished());
        message.setFinalRankings(buildFinalRankings());
        
        return message;
    }
    
    /**
     * 自分の手札を構築（カード文字列のリスト）
     */
    private List<String> buildMyHand() {
        List<Card> hand = context.getPlayerHands().get(targetPlayerId);
        if (hand == null) {
            return new ArrayList<>();
        }
        
        // Card オブジェクトを文字列に変換（例: "3S", "JH"）
        return hand.stream()
                .map(card -> card.toString())
                .collect(Collectors.toList());
    }
    
    /**
     * 場の情報を構築
     */
    private FieldInfo buildField() {
        Move lastMove = context.getLastMove();
        String lastPlayerId = context.getLastPlayerId();
        
        if (lastMove == null || lastPlayerId == null) {
            return null;
        }
        
        // Move オブジェクトからカード文字列のリストを取得
        List<String> fieldCards = lastMove.getCards().stream()
                .map(card -> card.toString())
                .collect(Collectors.toList());
        
        if (fieldCards.isEmpty()) {
            return null;
        }
        
        String playerName = playerNames.getOrDefault(lastPlayerId, "Unknown");
        
        return new FieldInfo(fieldCards, lastPlayerId, playerName);
    }

    /**
     * 流れた場の履歴を構築
     */
    private List<String> buildFieldHistory() {
        List<Card> history = context.getPlayedCardHistory();
        if (history == null || history.isEmpty()) {
            return new ArrayList<>();
        }

        return history.stream()
                .sorted((a, b) -> {
                    int rankCompare = Integer.compare(
                            a.getRank().getValue(),
                            b.getRank().getValue()
                    );
                    if (rankCompare != 0) {
                        return rankCompare;
                    }
                    if (a.getSuit() == null && b.getSuit() == null) {
                        return 0;
                    }
                    if (a.getSuit() == null) {
                        return 1;
                    }
                    if (b.getSuit() == null) {
                        return -1;
                    }
                    return a.getSuit().ordinal() - b.getSuit().ordinal();
                })
                .map(Card::toString)
                .collect(Collectors.toList());
    }
    
    /**
     * ゲームステータスを構築
     */
    private GameStatus buildGameStatus() {
        return new GameStatus(
                context.isRevolutionActive(),
                context.isJBackActive(),
                context.isReverseActive(),
                context.isSequenceActive()
        );
    }
    
    /**
     * 全プレイヤーの情報を構築
     */
    private List<PlayerInfo> buildPlayers() {
        List<PlayerInfo> players = new ArrayList<>();
        
        List<String> playerOrder = context.getPlayerOrder();
        if (playerOrder == null) {
            return players;
        }
        
        for (int i = 0; i < playerOrder.size(); i++) {
            String playerId = playerOrder.get(i);
            PlayerInfo info = buildPlayerInfo(playerId, i);
            players.add(info);
        }
        
        return players;
    }
    
    /**
     * 個別のプレイヤー情報を構築
     */
    private PlayerInfo buildPlayerInfo(String playerId, int seat) {
        PlayerInfo info = new PlayerInfo();
        
        info.setId(playerId);
        info.setName(playerNames.getOrDefault(playerId, "Player " + (seat + 1)));
        info.setSeat(seat);
        
        // カード枚数
        List<Card> hand = context.getPlayerHands().get(playerId);
        info.setCardCount(hand != null ? hand.size() : 0);
        
        // 現在のターンか
        info.setCurrentTurn(playerId.equals(context.getCurrentPlayerId()));
        
        // 完走したか
        boolean isFinished = context.getFinishedPlayers().contains(playerId);
        info.setFinished(isFinished);
        
        // 最後の行動
        String lastAction = context.getPlayerLastActions().getOrDefault(playerId, "WAITING");
        info.setLastAction(lastAction);
        
        // 行動詳細
        if ("PLAYED".equals(lastAction) && playerId.equals(context.getLastPlayerId())) {
            Move lastMove = context.getLastMove();
            if (lastMove != null && lastMove.getCards() != null && !lastMove.getCards().isEmpty()) {
                ActionDetail detail = new ActionDetail(lastMove.getCards().size());
                info.setLastActionDetail(detail);
            }
        } else if ("PASSED".equals(lastAction)) {
            ActionDetail detail = new ActionDetail(null);
            info.setLastActionDetail(detail);
        }
        
        // ランク情報
        Integer rank = context.getPlayerRankings().get(playerId);
        info.setRank(rank);
        if (rank != null) {
            info.setRankTitle(getRankTitle(rank));
        }
        
        // CPUプレイヤーか
        info.setCpu(cpuPlayers.getOrDefault(playerId, false));
        
        return info;
    }
    
    /**
     * イベント情報を構築
     */
    private List<GameEvent> buildEvents() {
        List<GameEvent> events = new ArrayList<>();
        
        if (result == null) {
            return events;
        }
        
        String playerId = targetPlayerId;
        
        // 革命
        if (result.isRevolutionTriggered()) {
            events.add(new GameEvent("REVOLUTION", "革命発動！", playerId));
        }
        
        // 11バック
        if (result.isJBackTriggered()) {
            events.add(new GameEvent("JBACK", "11バック発動！", playerId));
        }

        // リバース
        if (result.isReverseTriggered()) {
            events.add(new GameEvent("REVERSE", "9リバース発動！", playerId));
        }
        
        // 8切り
        if (result.isEightCutTriggered()) {
            events.add(new GameEvent("EIGHT_CUT", "8切り発動！", playerId));
        }
        
        // スキップ
        if (result.isSkipTriggered()) {
            int skipCount = result.getSkipCount();
            String message = skipCount + "人スキップ！";
            events.add(new GameEvent("SKIP", message, playerId));
        }
        
        // プレイヤー完走
        if (result.isPlayerFinished()) {
            String rankTitle = getRankTitle(result.getPlayerRank());
            String message = rankTitle + "確定！";
            events.add(new GameEvent("PLAYER_FINISHED", message, playerId));
        }
        
        // ゲーム終了
        if (result.isGameFinished()) {
            events.add(new GameEvent("GAME_FINISHED", "ゲーム終了！", null));
        }
        
        return events;
    }

    private GameStateMessage.SevenPassInfo buildSevenPassInfo(List<String> myCards) {
        GameContext.PendingSevenPass pending = context.getPendingSevenPass();
        if (pending == null) {
            return null;
        }

        GameStateMessage.SevenPassInfo info = new GameStateMessage.SevenPassInfo();
        info.setPending(true);
        info.setGiverId(pending.getGiverId());
        info.setGiverName(playerNames.getOrDefault(pending.getGiverId(), "Unknown"));
        info.setTargetId(pending.getTargetId());
        info.setTargetName(playerNames.getOrDefault(pending.getTargetId(), "Unknown"));
        info.setRequiredCards(pending.getRequiredCards());
        boolean canSelect = pending.getGiverId().equals(targetPlayerId);
        info.setCanSelect(canSelect);
        if (canSelect && myCards != null) {
            info.setSelectableCards(new ArrayList<>(myCards));
        }
        return info;
    }
    
    /**
     * 最終ランキングを構築
     */
    private List<RankingInfo> buildFinalRankings() {
        logger.debug("buildFinalRankings called. isGameFinished={}", context.isGameFinished());
        
        if (!context.isGameFinished()) {
            logger.debug("Game not finished, returning empty rankings");
            return new ArrayList<>();
        }
        
        List<RankingInfo> rankings = new ArrayList<>();
        Map<String, Integer> playerRankings = context.getPlayerRankings();
        
        logger.debug("Player rankings map: {}", playerRankings);
        
        if (playerRankings == null || playerRankings.isEmpty()) {
            logger.warn("Player rankings is null or empty!");
            return rankings;
        }
        
        // ランク順にソート
        playerRankings.entrySet().stream()
                .sorted(Map.Entry.comparingByValue())
                .forEach(entry -> {
                    String playerId = entry.getKey();
                    int rank = entry.getValue();
                    String playerName = playerNames.getOrDefault(playerId, "Unknown");
                    String rankTitle = getRankTitle(rank);
                    
                    logger.debug("Adding ranking: playerId={}, name={}, rank={}, title={}", 
                            playerId, playerName, rank, rankTitle);
                    
                    rankings.add(new RankingInfo(playerId, playerName, rank, rankTitle));
                });
        
        logger.info("Built {} final rankings", rankings.size());
        return rankings;
    }
    
    /**
     * ランク番号からランクタイトルを取得
     * プレイヤー数に応じて適切なタイトルを返す
     */
    private String getRankTitle(int rank) {
        int totalPlayers = context.getPlayerOrder().size();
        
        // 1位は常に大富豪
        if (rank == 1) {
            return "大富豪";
        }
        
        // 最下位は常に大貧民
        if (rank == totalPlayers) {
            return "大貧民";
        }
        
        // プレイヤー数に応じた中間順位の処理
        switch (totalPlayers) {
            case 2:
                // 2人: 大富豪、大貧民のみ（すでに処理済み）
                return "平民"; // 到達しないはず
                
            case 3:
                // 3人: 大富豪、平民、大貧民
                return "平民";
                
            case 4:
                // 4人: 大富豪、富豪、貧民、大貧民
                if (rank == 2) {
                    return "富豪";
                } else if (rank == 3) {
                    return "貧民";
                }
                break;
                
            case 5:
                // 5人: 大富豪、富豪、平民、貧民、大貧民
                if (rank == 2) {
                    return "富豪";
                } else if (rank == 3) {
                    return "平民";
                } else if (rank == 4) {
                    return "貧民";
                }
                break;
                
            default:
                // 6人以上: 大富豪、富豪、平民...、貧民、大貧民
                if (rank == 2) {
                    return "富豪";
                } else if (rank == totalPlayers - 1) {
                    return "貧民";
                } else {
                    return "平民";
                }
        }
        
        return "平民";
    }
}
