package com.tus.daihinmin.rules.effect;

import com.tus.daihinmin.engine.Card;
import com.tus.daihinmin.rules.context.RuleContext;

/**
 * 次のプレイヤーをスキップする効果
 * 例: 5飛びルールで5が出された時に次のプレイヤーの番をスキップ
 */
public class SkipNextPlayerEffect implements Effect {

    private final Integer fixedSkipCount;
    private final String countDataKey;
    private final int defaultCount;
    private final Integer rankToCount;

    /**
     * コンストラクタ（デフォルトは1人スキップ）
     */
    public SkipNextPlayerEffect() {
        this(1);
    }

    /**
     * 固定人数スキップ用コンストラクタ
     *
     * @param skipCount スキップする人数
     */
    public SkipNextPlayerEffect(int skipCount) {
        this(skipCount, null, 1);
    }

    /**
     * RuleContextに保存されたデータキーからスキップ人数を取得するコンストラクタ
     *
     * @param countDataKey RuleContext上のデータキー
     */
    public SkipNextPlayerEffect(String countDataKey) {
        this(countDataKey, 1);
    }

    /**
     * RuleContextのデータを利用するコンストラクタ
     *
     * @param countDataKey RuleContext上のデータキー
     * @param defaultCount データが存在しない場合のデフォルト人数
     */
    public SkipNextPlayerEffect(String countDataKey, int defaultCount) {
        this(null, countDataKey, defaultCount);
    }

    private SkipNextPlayerEffect(Integer fixedSkipCount, String countDataKey, int defaultCount) {
        this(fixedSkipCount, countDataKey, defaultCount, null);
    }

    private SkipNextPlayerEffect(Integer fixedSkipCount, String countDataKey, int defaultCount, Integer rankToCount) {
        this.fixedSkipCount = fixedSkipCount;
        this.countDataKey = countDataKey;
        this.defaultCount = Math.max(1, defaultCount);
        this.rankToCount = rankToCount;
    }

    /**
     * 特定ランクの枚数に基づいてスキップ人数を決定するエフェクトを生成
     *
     * @param rank ランク値（例: 5）
     * @return SkipNextPlayerEffect
     */
    public static SkipNextPlayerEffect forRank(int rank) {
        return forRank(rank, 1);
    }

    /**
     * 特定ランクの枚数に基づき、デフォルト人数も指定できるエフェクトを生成
     *
     * @param rank ランク値
     * @param defaultCount データが存在しない場合のデフォルト人数
     * @return SkipNextPlayerEffect
     */
    public static SkipNextPlayerEffect forRank(int rank, int defaultCount) {
        return new SkipNextPlayerEffect(null, "card_count_rank_" + rank, defaultCount, rank);
    }

    @Override
    public void apply(RuleContext context) {
        int effectiveSkipCount = calculateSkipCount(context);

        if (effectiveSkipCount <= 0) {
            return;
        }

        // 他プレイヤー人数を超えないように調整
        if (context.getActivePlayers() != null && !context.getActivePlayers().isEmpty()) {
            int maxSkips = Math.max(0, context.getActivePlayers().size() - 1);
            effectiveSkipCount = Math.min(effectiveSkipCount, maxSkips);
        }

        if (effectiveSkipCount <= 0) {
            return;
        }

        context.setShouldSkipNextPlayer(true);
        context.setSkipCount(effectiveSkipCount);
    }

    private int calculateSkipCount(RuleContext context) {
        int counted = resolveDynamicSkipCount(context);
        if (counted > 0) {
            return counted;
        }

        if (fixedSkipCount != null) {
            return fixedSkipCount;
        }

        return defaultCount;
    }

    private int resolveDynamicSkipCount(RuleContext context) {
        if (context == null || countDataKey == null) {
            return 0;
        }

        int storedCount = context.getIntData(countDataKey, -1);
        if (storedCount > 0) {
            return storedCount;
        }

        int countedFromCards = countCardsForRank(context);
        if (countedFromCards > 0) {
            // Persist for any chained effects that might inspect the context later.
            context.setData(countDataKey, countedFromCards);
            return countedFromCards;
        }

        return 0;
    }

    private int countCardsForRank(RuleContext context) {
        Integer rank = rankToCount != null ? rankToCount : deriveRankFromDataKey();
        if (rank == null) {
            return 0;
        }

        if (context.getPlayedCards() == null || context.getPlayedCards().isEmpty()) {
            return 0;
        }

        int count = 0;
        for (Card card : context.getPlayedCards()) {
            if (card.getRank().getValue() == rank) {
                count++;
            }
        }
        return count;
    }

    private Integer deriveRankFromDataKey() {
        if (countDataKey == null) {
            return null;
        }

        final String prefix = "card_count_rank_";
        if (!countDataKey.startsWith(prefix)) {
            return null;
        }

        try {
            return Integer.parseInt(countDataKey.substring(prefix.length()));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    @Override
    public String getType() {
        return "SKIP_NEXT_PLAYER";
    }

    @Override
    public String getDescription() {
        if (countDataKey != null) {
            return "RuleContext(" + countDataKey + ") に基づいて次のプレイヤーをスキップ";
        }
        return "次のプレイヤーを" + getConfiguredSkipCount() + "人スキップ";
    }

    /**
     * 設定されているスキップ人数を取得（データキーがある場合はデフォルト値）
     */
    public int getConfiguredSkipCount() {
        if (fixedSkipCount != null) {
            return fixedSkipCount;
        }
        return defaultCount;
    }

    /**
     * 使用しているデータキーを取得
     */
    public String getCountDataKey() {
        return countDataKey;
    }

    @Override
    public String toString() {
        return "SkipNextPlayerEffect{" +
                "fixedSkipCount=" + fixedSkipCount +
                ", countDataKey='" + countDataKey + '\'' +
                ", defaultCount=" + defaultCount +
                ", rankToCount=" + rankToCount +
                '}';
    }
}
