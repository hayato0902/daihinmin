package com.tus.daihinmin.rules.condition;

import com.tus.daihinmin.rules.context.RuleContext;

/**
 * 常に真を返す条件
 * 無条件でルールを発動させたい場合に使用
 */
public class AlwaysTrueCondition implements Condition {
    
    @Override
    public boolean evaluate(RuleContext context) {
        return true;
    }
    
    @Override
    public String getType() {
        return "ALWAYS_TRUE";
    }
    
    @Override
    public String toString() {
        return "AlwaysTrueCondition{}";
    }
}