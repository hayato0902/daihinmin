package com.tus.daihinmin.rules.effect;

import com.tus.daihinmin.rules.context.RuleContext;
import com.tus.daihinmin.engine.Card;

/**
 * 次のプレイヤーをスキップする効果
 * 例: 5飛びルールで5が出された時に次のプレイヤーの番をスキップ
 */
public class SkipNextPlayerEffect implements Effect {
    
    @Override
    public void apply(RuleContext context) {
    long fiveCount = context.getPlayedCards().stream()
            .filter(card -> card.getRank() == Card.Rank.FIVE)
            .count();
        int skip = Math.min((int) fiveCount, context.getActivePlayers().size() - 1);
        context.setSkipCount(skip);
        context.setShouldSkipNextPlayer(skip > 0);
    }
    
    @Override
    public String getType() {
        return "SKIP_NEXT_PLAYER";
    }
    
    @Override
    public String getDescription() {
        return "次のプレイヤーを5を出した枚数人スキップ";
    }
    
    @Override
    public String toString() {
        return "SkipNextPlayerEffect{dynamic}";
    }
}