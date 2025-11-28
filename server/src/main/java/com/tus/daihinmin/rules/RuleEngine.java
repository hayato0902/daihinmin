package com.tus.daihinmin.rules;

import com.tus.daihinmin.engine.Card;
import com.tus.daihinmin.engine.Move;
import com.tus.daihinmin.rules.context.RuleContext;
import com.tus.daihinmin.rules.effect.Effect;
import com.tus.daihinmin.rules.model.Rule;
import com.tus.daihinmin.rules.model.RuleSet;
import com.tus.daihinmin.rules.timing.RuleTiming;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * ルールエンジン
 * ルールの評価と効果の適用を担当
 */
@Component
public class RuleEngine {
    
    private static final Logger logger = LoggerFactory.getLogger(RuleEngine.class);
    
    /**
     * 指定されたタイミングでルールを評価し、適用する
     * 
     * @param timing ルールのタイミング
     * @param context ルールコンテキスト
     * @param ruleSet 適用するルールセット
     * @return 評価結果
     */
    public RuleEvaluationResult evaluateRules(RuleTiming timing, RuleContext context, RuleSet ruleSet) {
        if (ruleSet == null) {
            logger.warn("RuleSet is null, skipping rule evaluation");
            return new RuleEvaluationResult(false, new ArrayList<>());
        }
        
        List<Rule> applicableRules = ruleSet.getRulesByTiming(timing);
        List<String> triggeredRuleIds = new ArrayList<>();
        boolean anyTriggered = false;
        
        logger.debug("Evaluating {} rules for timing: {}", applicableRules.size(), timing);
        
        for (Rule rule : applicableRules) {
            if (!rule.isEnabled()) {
                continue;
            }
            
            try {
                // 条件を評価
                boolean conditionMet = rule.getCondition().evaluate(context);
                
                if (conditionMet) {
                    logger.info("Rule triggered: {} ({})", rule.getName(), rule.getId());
                    
                    // 効果を適用
                    for (Effect effect : rule.getEffects()) {
                        logger.debug("Applying effect: {}", effect.getType());
                        effect.apply(context);
                    }
                    
                    triggeredRuleIds.add(rule.getId());
                    anyTriggered = true;
                }
            } catch (Exception e) {
                logger.error("Error evaluating rule: " + rule.getId(), e);
                // エラーが発生してもルール評価を継続
            }
        }
        
        return new RuleEvaluationResult(anyTriggered, triggeredRuleIds);
    }
    
    /**
     * 単一のルールを評価する
     * 
     * @param rule 評価するルール
     * @param context ルールコンテキスト
     * @return ルールが発動した場合true
     */
    public boolean evaluateRule(Rule rule, RuleContext context) {
        if (rule == null || !rule.isEnabled()) {
            return false;
        }
        
        try {
            boolean conditionMet = rule.getCondition().evaluate(context);
            
            if (conditionMet) {
                logger.info("Rule triggered: {} ({})", rule.getName(), rule.getId());
                
                for (Effect effect : rule.getEffects()) {
                    effect.apply(context);
                }
                
                return true;
            }
        } catch (Exception e) {
            logger.error("Error evaluating rule: " + rule.getId(), e);
        }
        
        return false;
    }
    
    /**
     * RuleContextを作成するヘルパーメソッド
     * 
     * @param playerId プレイヤーID
     * @param playedCards 出されたカード
     * @param currentMove 現在の手
     * @param lastMove 直前の手
     * @param lastPlayerId 直前のプレイヤーID
     * @param playerHands 全プレイヤーの手札
     * @param activePlayers アクティブなプレイヤーリスト
     * @param consecutivePasses 連続パス数
     * @param revolutionActive 革命状態
     * @param jBackActive Jバック状態
     * @param sequenceActive シーケンス状態
     * @param reverseActive リバース状態
     * @return 生成されたRuleContext
     */
    public static RuleContext createContext(
            String playerId,
            List<Card> playedCards,
            Move currentMove,
            Move lastMove,
            String lastPlayerId,
            Map<String, List<Card>> playerHands,
            List<String> activePlayers,
            int consecutivePasses,
            boolean revolutionActive,
            boolean jBackActive,
            boolean sequenceActive,
            boolean reverseActive) {
        
        return new RuleContext.Builder()
                .playerId(playerId)
                .playedCards(playedCards)
                .currentMove(currentMove)
                .lastMove(lastMove)
                .lastPlayerId(lastPlayerId)
                .playerHands(playerHands)
                .activePlayers(activePlayers)
                .consecutivePasses(consecutivePasses)
                .revolutionActive(revolutionActive)
                .jBackActive(jBackActive)
                .sequenceActive(sequenceActive)
                .reverseActive(reverseActive)
                .build();
    }
    
    /**
     * ルール評価結果
     */
    public static class RuleEvaluationResult {
        private final boolean triggered;
        private final List<String> triggeredRuleIds;
        
        public RuleEvaluationResult(boolean triggered, List<String> triggeredRuleIds) {
            this.triggered = triggered;
            this.triggeredRuleIds = new ArrayList<>(triggeredRuleIds);
        }
        
        /**
         * いずれかのルールが発動したか
         */
        public boolean isTriggered() {
            return triggered;
        }
        
        /**
         * 発動したルールのIDリスト
         */
        public List<String> getTriggeredRuleIds() {
            return new ArrayList<>(triggeredRuleIds);
        }
        
        /**
         * 特定のルールが発動したか確認
         */
        public boolean hasTriggeredRule(String ruleId) {
            return triggeredRuleIds.contains(ruleId);
        }
        
        /**
         * 発動したルールの数
         */
        public int getTriggeredRuleCount() {
            return triggeredRuleIds.size();
        }
        
        @Override
        public String toString() {
            return "RuleEvaluationResult{" +
                    "triggered=" + triggered +
                    ", triggeredRuleIds=" + triggeredRuleIds +
                    '}';
        }
    }
}