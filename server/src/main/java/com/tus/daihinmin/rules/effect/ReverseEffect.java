package com.tus.daihinmin.rules.effect;

import com.tus.daihinmin.rules.context.RuleContext;

/**
 * 9リバースの効果
 * 9が出された時にプレイヤーのカードを出す順番を逆回りにする
 * 例: 9が含まれるカードが出された時に発動
 */
public class ReverseEffect implements Effect {
    
    @Override
    public void apply(RuleContext context) {
        // 逆回り状態をトグル（切り替え）
        context.setReverseActive(!context.isReverseActive());
    }
    
    @Override
    public String getType() {
        return "REVERSE";
    }
    
    @Override
    public String getDescription() {
        return "9リバース（プレイヤーの順番を逆回りにする）";
    }
    
    @Override
    public String toString() {
        return "ReverseEffect{}";
    }
}