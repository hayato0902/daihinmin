package com.tus.daihinmin.rules.effect;

import com.tus.daihinmin.rules.context.RuleContext;

/**
 * ルール効果のインターフェース
 * 全ての効果はこのインターフェースを実装する
 */
public interface Effect {
    /**
     * 効果を適用する
     * 
     * @param context ルール評価コンテキスト（効果によって状態が変更される）
     */
    void apply(RuleContext context);
    
    /**
     * 効果のタイプを取得
     * 
     * @return 効果タイプの文字列表現
     */
    String getType();
    
    /**
     * 効果の説明を取得
     * 
     * @return 効果の説明文
     */
    default String getDescription() {
        return getType();
    }
}