package com.tus.daihinmin.rules.effect;

import com.tus.daihinmin.rules.context.RuleContext;

/**
 * 場を流す効果
 * 例: 8切りルールで8が出された時に場をクリアする
 */
public class ClearFieldEffect implements Effect {
    
    @Override
    public void apply(RuleContext context) {
        // 場を流すフラグを立てる
        context.setShouldClearField(true);
    }
    
    @Override
    public String getType() {
        return "CLEAR_FIELD";
    }
    
    @Override
    public String getDescription() {
        return "場を流す";
    }
    
    @Override
    public String toString() {
        return "ClearFieldEffect{}";
    }
}