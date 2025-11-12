package com.tus.daihinmin.rules.condition;

import com.tus.daihinmin.engine.Card;
import com.tus.daihinmin.rules.context.RuleContext;

/**
 * 出されたカードに特定のランク（数字）が含まれているかを判定する条件
 * 例: 8切りルールの条件として「8が含まれている」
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
        
        // 出されたカードの中に指定されたランクが含まれているかチェック
        for (Card card : context.getPlayedCards()) {
            if (card.getRank().getValue() == rank) {
                return true;
            }
        }
        
        return false;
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
    
    @Override
    public String toString() {
        return "CardContainsRankCondition{rank=" + rank + "}";
    }
}