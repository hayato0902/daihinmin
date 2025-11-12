package com.tus.daihinmin.rules.condition;

import com.tus.daihinmin.rules.context.RuleContext;

/**
 * ルール条件のインターフェース
 * 全ての条件はこのインターフェースを実装する
 */
public interface Condition {
    /**
     * 条件を評価する
     * 
     * @param context ルール評価コンテキスト
     * @return 条件が満たされている場合true
     */
    boolean evaluate(RuleContext context);
    
    /**
     * 条件のタイプを取得
     * 
     * @return 条件タイプの文字列表現
     */
    String getType();
}