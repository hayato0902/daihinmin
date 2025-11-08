package com.tus.daihinmin.rules.effect;

import com.tus.daihinmin.rules.context.RuleContext;

/**
 * 次のプレイヤーをスキップする効果
 * 例: 5飛びルールで5が出された時に次のプレイヤーの番をスキップ
 */
public class SkipNextPlayerEffect implements Effect {
    
    private final int skipCount;
    
    /**
     * コンストラクタ（デフォルトは1人スキップ）
     */
    public SkipNextPlayerEffect() {
        this(1);
    }
    
    /**
     * コンストラクタ
     * 
     * @param skipCount スキップする人数
     */
    public SkipNextPlayerEffect(int skipCount) {
        this.skipCount = skipCount;
    }
    
    @Override
    public void apply(RuleContext context) {
        // スキップフラグを立てる
        context.setShouldSkipNextPlayer(true);
        context.setSkipCount(skipCount);
    }
    
    @Override
    public String getType() {
        return "SKIP_NEXT_PLAYER";
    }
    
    @Override
    public String getDescription() {
        return "次のプレイヤーを" + skipCount + "人スキップ";
    }
    
    /**
     * スキップする人数を取得
     */
    public int getSkipCount() {
        return skipCount;
    }
    
    @Override
    public String toString() {
        return "SkipNextPlayerEffect{skipCount=" + skipCount + "}";
    }
}