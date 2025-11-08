package com.tus.daihinmin.rules.effect;

import com.tus.daihinmin.rules.context.RuleContext;

/**
 * Jバック（イレブンバック）の効果
 * Jが出された時にカードの強弱を一時的に逆転させる
 * 例: Jが含まれるカードが出された時に発動
 */
public class JBackEffect implements Effect {
    
    @Override
    public void apply(RuleContext context) {
        // Jバック状態をトグル（切り替え）
        context.setJBackActive(!context.isJBackActive());
    }
    
    @Override
    public String getType() {
        return "J_BACK";
    }
    
    @Override
    public String getDescription() {
        return "Jバック（カードの強弱を一時的に逆転）";
    }
    
    @Override
    public String toString() {
        return "JBackEffect{}";
    }
}