package com.tus.daihinmin.rules.condition;

import com.tus.daihinmin.engine.Card;
import com.tus.daihinmin.rules.context.RuleContext;

/**
 * 出されたカードに特定のランク（数字）が含まれているかを判定する条件
 * 例: 8切りルールの条件として「8が含まれている」
 * 
 * このConditionは、指定されたランクの枚数をカウントし、
 * RuleContextに保存します。Effectはこの情報を使用できます。
 * データキー: "card_count_rank_[ランク番号]"
 */
public class CardContainsRankCondition implements Condition {
    private final int rank;
    
    /**
     * コンストラクタ
     * 
     * @param rank チェックするランクの値（3-15）
     */
    public CardContainsRankCondition(int rank) {
        this.rank = rank;
    }
    
    @Override
    public boolean evaluate(RuleContext context) {
        if (context.getPlayedCards() == null || context.getPlayedCards().isEmpty()) {
            return false;
        }
        
        // 出されたカードの中に指定されたランクが何枚含まれているかカウント
        int count = 0;
        for (Card card : context.getPlayedCards()) {
            // 通常カードのランクチェック
            if (card.getRank().getValue() == rank) {
                count++;
            }
            // ジョーカーで代替ランクが設定されている場合もチェック
            else if (card.isJokerWithSubstitute() && card.getSubstituteRank().getValue() == rank) {
                count++;
            }
        }
        
        // カウント結果をコンテキストに保存（Effectで使用可能）
        String dataKey = getDataKey();
        context.setData(dataKey, count);
        
        // 1枚以上含まれていればtrue
        return count > 0;
    }
    
    @Override
    public String getType() {
        return "CARD_CONTAINS_RANK";
    }
    
    /**
     * チェックするランクを取得
     */
    public int getRank() {
        return rank;
    }
    
    /**
     * このConditionがRuleContextに保存するデータのキーを取得
     * 
     * @return データキー
     */
    public String getDataKey() {
        return "card_count_rank_" + rank;
    }
    
    @Override
    public String toString() {
        return "CardContainsRankCondition{rank=" + rank + "}";
    }
}