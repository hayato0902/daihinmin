package com.tus.daihinmin.rules.condition;

import com.tus.daihinmin.rules.context.RuleContext;

/**
 * 出されたカードの枚数が特定の数に一致するかを判定する条件
 * 例: 革命ルールの条件として「4枚以上」
 */
public class CardCountCondition implements Condition {
    
    /**
     * 比較演算子
     */
    public enum Operator {
        EQUAL,              // ==
        GREATER_THAN,       // >
        GREATER_OR_EQUAL,   // >=
        LESS_THAN,          // <
        LESS_OR_EQUAL       // <=
    }
    
    private final int count;
    private final Operator operator;
    
    /**
     * コンストラクタ（デフォルトは等価比較）
     * 
     * @param count チェックする枚数
     */
    public CardCountCondition(int count) {
        this(count, Operator.EQUAL);
    }
    
    /**
     * コンストラクタ
     * 
     * @param count チェックする枚数
     * @param operator 比較演算子
     */
    public CardCountCondition(int count, Operator operator) {
        this.count = count;
        this.operator = operator;
    }
    
    @Override
    public boolean evaluate(RuleContext context) {
        if (context.getPlayedCards() == null) {
            return false;
        }
        
        int actualCount = context.getPlayedCards().size();
        
        switch (operator) {
            case EQUAL:
                return actualCount == count;
            case GREATER_THAN:
                return actualCount > count;
            case GREATER_OR_EQUAL:
                return actualCount >= count;
            case LESS_THAN:
                return actualCount < count;
            case LESS_OR_EQUAL:
                return actualCount <= count;
            default:
                return false;
        }
    }
    
    @Override
    public String getType() {
        return "CARD_COUNT";
    }
    
    /**
     * チェックする枚数を取得
     */
    public int getCount() {
        return count;
    }
    
    /**
     * 比較演算子を取得
     */
    public Operator getOperator() {
        return operator;
    }
    
    @Override
    public String toString() {
        return "CardCountCondition{count=" + count + ", operator=" + operator + "}";
    }
}