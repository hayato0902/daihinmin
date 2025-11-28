package com.tus.daihinmin.rules.effect;

import com.tus.daihinmin.rules.context.RuleContext;

/**
 * 9リバース効果
 * 9が出されたら以降場が流れるまでターン順を逆回りにする
 */
public class ReverseEffect implements Effect {
    
    @Override
    public void apply(RuleContext context) {
        // リバース状態をtrueにセット（場が流れるまで維持）
        context.setReverseActive(true);
    }
    
    @Override
    public String getType() {
        return "REVERSE";
    }
    
    @Override
    public String getDescription() {
        return "9が出されたらターン順を逆回りにする（場が流れるまで維持）";
    }
    
    @Override
    public String toString() {
        return "ReverseEffect{}";
    }
}
