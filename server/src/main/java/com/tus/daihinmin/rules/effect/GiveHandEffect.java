package com.tus.daihinmin.rules.effect;

import com.tus.daihinmin.engine.Card;
import com.tus.daihinmin.rules.context.RuleContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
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
        // コンテキストから渡すカード枚数を取得
        int cardCount = context.getIntData(countDataKey, defaultCount);
        
        if (cardCount <= 0) {
            logger.debug("No cards to give (count: {})", cardCount);
            return;
        }
        
        // 現在のプレイヤーと次のプレイヤーを取得
        String currentPlayerId = context.getPlayerId();
        String nextPlayerId = getNextPlayer(context, currentPlayerId);
        
        if (nextPlayerId == null) {
            logger.warn("Cannot determine next player for give hand effect");
            return;
        }
        
        // 現在のプレイヤーの手札を取得
        List<Card> currentHand = context.getPlayerHands().get(currentPlayerId);
        if (currentHand == null || currentHand.isEmpty()) {
            logger.debug("Current player has no cards to give");
            return;
        }
        
        // 渡すカード枚数を調整（手札より多い場合は手札の枚数に制限）
        int actualCount = Math.min(cardCount, currentHand.size());
        
        // カードを選択（上位から自動選択）
        List<Card> cardsToGive = selectCardsToGive(currentHand, actualCount);
        
        // カードを転送
        transferCards(context, currentPlayerId, nextPlayerId, cardsToGive);
        
        logger.info("[GiveHandEffect] {} -> {} へ {} 枚のカードを渡しました", 
                    currentPlayerId, nextPlayerId, cardsToGive.size());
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
    
    /**
     * 渡すカードを選択（最も強いカードから選択）
     * 
     * @param hand プレイヤーの手札
     * @param count 選択する枚数
     * @return 選択されたカードのリスト
     */
    private List<Card> selectCardsToGive(List<Card> hand, int count) {
        List<Card> sortedHand = new ArrayList<>(hand);
        
        // カードを強さ順にソート（降順：強いカードが先頭）
        sortedHand.sort((c1, c2) -> Integer.compare(c2.getRank().getValue(), c1.getRank().getValue()));
        
        // 上位のカードを選択
        List<Card> selected = new ArrayList<>();
        for (int i = 0; i < count && i < sortedHand.size(); i++) {
            selected.add(sortedHand.get(i));
        }
        
        return selected;
    }
    
    /**
     * カードを転送
     * 
     * @param context ルールコンテキスト
     * @param fromPlayerId カードを渡すプレイヤーID
     * @param toPlayerId カードを受け取るプレイヤーID
     * @param cards 転送するカード
     */
    private void transferCards(RuleContext context, String fromPlayerId, String toPlayerId, List<Card> cards) {
        if (cards == null || cards.isEmpty()) {
            return;
        }
        
        // プレイヤーの手札を取得
        List<Card> fromHand = new ArrayList<>(context.getPlayerHands().get(fromPlayerId));
        List<Card> toHand = new ArrayList<>(context.getPlayerHands().get(toPlayerId));
        
        // カードを転送
        for (Card card : cards) {
            if (fromHand.remove(card)) {
                toHand.add(card);
            } else {
                logger.warn("Failed to remove card from hand: {}", card);
            }
        }
        
        // 手札を更新
        context.getPlayerHands().put(fromPlayerId, fromHand);
        context.getPlayerHands().put(toPlayerId, toHand);
        
        // 転送情報を動的データに保存（他のシステムで参照できるように）
        context.setData("give_hand_from", fromPlayerId);
        context.setData("give_hand_to", toPlayerId);
        context.setData("give_hand_count", cards.size());
        context.setData("give_hand_cards", new ArrayList<>(cards));
    }
    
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