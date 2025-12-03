package com.tus.daihinmin.rules.effect;

import com.tus.daihinmin.engine.Card;
import com.tus.daihinmin.rules.context.RuleContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

/**
 * カードを次のプレイヤーに渡す効果
 * 例: 7渡しルールで7が出された時に、7の枚数分のカードを次のプレイヤーに渡す
 * 
 * このEffectは、RuleContextの動的データから渡すカード枚数を取得します。
 * CardContainsRankConditionと組み合わせて使用することを想定しています。
 */
public class GiveHandEffect implements Effect {
    
    private static final Logger logger = LoggerFactory.getLogger(GiveHandEffect.class);
    
    private final String countDataKey;
    private final int defaultCount;
    
    /**
     * コンストラクタ
     * 
     * @param countDataKey RuleContextから取得する枚数データのキー
     * @param defaultCount データが存在しない場合のデフォルト枚数
     */
    public GiveHandEffect(String countDataKey, int defaultCount) {
        this.countDataKey = countDataKey;
        this.defaultCount = defaultCount;
    }
    
    /**
     * コンストラクタ（デフォルト枚数1枚）
     * 
     * @param countDataKey RuleContextから取得する枚数データのキー
     */
    public GiveHandEffect(String countDataKey) {
        this(countDataKey, 1);
    }
    
    /**
     * 特定のランクに基づいてGiveHandEffectを作成するファクトリメソッド
     * CardContainsRankConditionと組み合わせて使用する場合に便利
     * 
     * @param rank カードのランク（7の場合は7を指定）
     * @return GiveHandEffectのインスタンス
     */
    public static GiveHandEffect forRank(int rank) {
        return new GiveHandEffect("card_count_rank_" + rank, 1);
    }
    
    @Override
    public void apply(RuleContext context) {
        int cardCount = context.getIntData(countDataKey, defaultCount);

        if (cardCount <= 0) {
            logger.debug("No cards to give (count: {})", cardCount);
            return;
        }

        String currentPlayerId = context.getPlayerId();
        String nextPlayerId = getNextPlayer(context, currentPlayerId);

        if (nextPlayerId == null) {
            logger.warn("Cannot determine next player for give hand effect");
            return;
        }

        List<Card> currentHand = context.getPlayerHands().get(currentPlayerId);
        if (currentHand == null || currentHand.isEmpty()) {
            logger.debug("Current player has no cards to give");
            return;
        }

        int actualCount = Math.min(cardCount, currentHand.size());

        context.setData("give_hand_from", currentPlayerId);
        context.setData("give_hand_to", nextPlayerId);
        context.setData("give_hand_required", actualCount);
        context.setData("give_hand_count_key", countDataKey);
        context.setData("give_hand_effect_triggered", true);

        logger.info("[GiveHandEffect] {} -> {} に {} 枚のカード受け渡しを要求", 
                    currentPlayerId, nextPlayerId, actualCount);
    }
    
    /**
     * 次のプレイヤーIDを取得
     * 
     * @param context ルールコンテキスト
     * @param currentPlayerId 現在のプレイヤーID
     * @return 次のプレイヤーID（取得できない場合はnull）
     */
    private String getNextPlayer(RuleContext context, String currentPlayerId) {
        List<String> activePlayers = context.getActivePlayers();
        if (activePlayers == null || activePlayers.isEmpty()) {
            return null;
        }
        
        int currentIndex = activePlayers.indexOf(currentPlayerId);
        if (currentIndex < 0) {
            return null;
        }
        
        // 次のプレイヤーを取得（最後の場合は最初に戻る）
        int nextIndex = (currentIndex + 1) % activePlayers.size();
        return activePlayers.get(nextIndex);
    }
    
    // 過去の自動カード選択/転送ロジックは不要になったため削除
    
    @Override
    public String getType() {
        return "GIVE_HAND";
    }
    
    @Override
    public String getDescription() {
        return "次のプレイヤーにカードを渡す";
    }
    
    /**
     * 枚数データのキーを取得
     */
    public String getCountDataKey() {
        return countDataKey;
    }
    
    /**
     * デフォルト枚数を取得
     */
    public int getDefaultCount() {
        return defaultCount;
    }
    
    @Override
    public String toString() {
        return "GiveHandEffect{" +
                "countDataKey='" + countDataKey + '\'' +
                ", defaultCount=" + defaultCount +
                '}';
    }
}
