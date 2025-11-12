package com.tus.daihinmin.rules.effect;

import com.tus.daihinmin.rules.context.RuleContext;

/**
 * 革命の効果
 * カードの強弱を逆転させる
 * 例: 4枚以上のカードが出された時に発動
 */
public class RevolutionEffect implements Effect {
    
    @Override
    public void apply(RuleContext context) {
        // 革命状態を反転させる
        context.setRevolutionActive(!context.isRevolutionActive());
    }
    
    @Override
    public String getType() {
        return "REVOLUTION";
    }
    
    @Override
    public String getDescription() {
        return "革命（カードの強弱を逆転）";
    }
    
    @Override
    public String toString() {
        return "RevolutionEffect{}";
    }
}