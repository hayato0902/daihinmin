package com.tus.daihinmin.rules.parser;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tus.daihinmin.dto.rules.RuleDto;
import com.tus.daihinmin.dto.rules.RuleSetDto;
import com.tus.daihinmin.rules.condition.Condition;
import com.tus.daihinmin.rules.effect.Effect;
import com.tus.daihinmin.rules.model.Rule;
import com.tus.daihinmin.rules.model.RuleSet;
import com.tus.daihinmin.rules.timing.RuleTiming;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * JSONからルールオブジェクトを生成するパーサークラス
 * ルールセット全体をJSONから読み込んで構築する責任を持つ
 */
@Service
public class RuleParser {
    
    private static final Logger logger = LoggerFactory.getLogger(RuleParser.class);
    private final ObjectMapper objectMapper;
    
    public RuleParser(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }
    
    /**
     * JSON文字列からRuleSetを生成
     * 
     * @param json RuleSetのJSON文字列
     * @return 生成されたRuleSet
     * @throws IOException JSON解析エラー
     */
    public RuleSet parseRuleSet(String json) throws IOException {
        @SuppressWarnings("unchecked")
        Map<String, Object> data = objectMapper.readValue(json, Map.class);
        return parseRuleSetFromMap(data);
    }
    
    /**
     * DTOからRuleSetを生成（推奨）
     * Spring Bootの@RequestBodyで受け取ったDTOを変換する
     * 
     * @param dto RuleSetのDTO
     * @return 生成されたRuleSet
     */
    public RuleSet parseRuleSetFromDto(RuleSetDto dto) {
        List<Rule> rules = new ArrayList<>();
        
        if (dto.getRules() != null) {
            for (RuleDto ruleDto : dto.getRules()) {
                try {
                    Rule rule = parseRuleFromDto(ruleDto);
                    rules.add(rule);
                } catch (Exception e) {
                    logger.error("Failed to parse rule: " + ruleDto, e);
                    // エラーが発生したルールはスキップして続行
                }
            }
        }
        
        return new RuleSet(
            dto.getId(),
            dto.getName(),
            dto.getDescription(),
            rules,
            dto.getJokerCount() != null ? dto.getJokerCount() : 0
        );
    }
    
    /**
     * MapからRuleSetを生成（後方互換性のため残す）
     * 
     * @param data RuleSetのMapデータ
     * @return 生成されたRuleSet
     */
    @SuppressWarnings("unchecked")
    public RuleSet parseRuleSetFromMap(Map<String, Object> data) {
        String id = (String) data.getOrDefault("id", "custom");
        String name = (String) data.getOrDefault("name", "Custom Rule Set");
        String description = (String) data.getOrDefault("description", "");
        
        List<Rule> rules = new ArrayList<>();
        List<Map<String, Object>> rulesData = (List<Map<String, Object>>) data.get("rules");
        
        if (rulesData != null) {
            for (Map<String, Object> ruleData : rulesData) {
                try {
                    Rule rule = parseRuleFromMap(ruleData);
                    rules.add(rule);
                } catch (Exception e) {
                    logger.error("Failed to parse rule: " + ruleData, e);
                    // エラーが発生したルールはスキップして続行
                }
            }
        }
        
        int jokerCount = 0;
        if (data.containsKey("jokerCount")) {
            Object jc = data.get("jokerCount");
            if (jc instanceof Number) {
                jokerCount = ((Number) jc).intValue();
            } else if (jc instanceof String) {
                try {
                    jokerCount = Integer.parseInt((String) jc);
                } catch (NumberFormatException e) {
                    logger.warn("Invalid jokerCount value: {}", jc);
                }
            }
        }

        return new RuleSet(id, name, description, rules, jokerCount);
    }
    
    /**
     * JSON文字列からRuleを生成
     * 
     * @param json RuleのJSON文字列
     * @return 生成されたRule
     * @throws IOException JSON解析エラー
     */
    public Rule parseRule(String json) throws IOException {
        @SuppressWarnings("unchecked")
        Map<String, Object> data = objectMapper.readValue(json, Map.class);
        return parseRuleFromMap(data);
    }
    
    /**
     * DTOからRuleを生成（推奨）
     * Spring Bootの@RequestBodyで受け取ったDTOを変換する
     * 
     * @param dto RuleのDTO
     * @return 生成されたRule
     */
    public Rule parseRuleFromDto(RuleDto dto) {
        // タイミングの解析
        RuleTiming timing = RuleTiming.fromCode(dto.getTiming());
        
        // 条件の解析
        Condition condition = ConditionFactory.createCondition(dto.getCondition());
        
        // 効果の解析
        List<Effect> effects = new ArrayList<>();
        if (dto.getEffects() != null && !dto.getEffects().isEmpty()) {
            for (Map<String, Object> effectData : dto.getEffects()) {
                Effect effect = EffectFactory.createEffect(effectData);
                effects.add(effect);
            }
        }
        
        if (effects.isEmpty()) {
            throw new IllegalArgumentException("At least one effect is required");
        }
        
        // Ruleオブジェクトの構築
        return new Rule.Builder()
                .id(dto.getId())
                .name(dto.getName())
                .description(dto.getDescription())
                .timing(timing)
                .condition(condition)
                .effects(effects)
                .priority(dto.getPriority())
                .enabled(dto.getEnabled())
                .build();
    }
    
    /**
     * MapからRuleを生成（後方互換性のため残す）
     * 
     * @param data RuleのMapデータ
     * @return 生成されたRule
     */
    @SuppressWarnings("unchecked")
    public Rule parseRuleFromMap(Map<String, Object> data) {
        // 必須フィールドの取得
        String id = (String) data.get("id");
        String name = (String) data.get("name");
        String description = (String) data.getOrDefault("description", "");
        
        // タイミングの解析
        String timingStr = (String) data.get("timing");
        if (timingStr == null) {
            throw new IllegalArgumentException("Rule timing is required");
        }
        RuleTiming timing = RuleTiming.fromCode(timingStr);
        
        // 条件の解析
        Map<String, Object> conditionData = (Map<String, Object>) data.get("condition");
        Condition condition = ConditionFactory.createCondition(conditionData);
        
        // 効果の解析
        List<Effect> effects = new ArrayList<>();
        Object effectsObj = data.get("effects");
        
        if (effectsObj instanceof List) {
            List<Map<String, Object>> effectsData = (List<Map<String, Object>>) effectsObj;
            for (Map<String, Object> effectData : effectsData) {
                Effect effect = EffectFactory.createEffect(effectData);
                effects.add(effect);
            }
        } else if (effectsObj instanceof Map) {
            // 単一の効果オブジェクトの場合
            Map<String, Object> effectData = (Map<String, Object>) effectsObj;
            Effect effect = EffectFactory.createEffect(effectData);
            effects.add(effect);
        }
        
        if (effects.isEmpty()) {
            throw new IllegalArgumentException("At least one effect is required");
        }
        
        // オプショナルフィールド
        int priority = 0;
        if (data.containsKey("priority")) {
            Object priorityObj = data.get("priority");
            if (priorityObj instanceof Number) {
                priority = ((Number) priorityObj).intValue();
            }
        }
        
        boolean enabled = true;
        if (data.containsKey("enabled")) {
            Object enabledObj = data.get("enabled");
            if (enabledObj instanceof Boolean) {
                enabled = (Boolean) enabledObj;
            }
        }
        
        // Ruleオブジェクトの構築
        return new Rule.Builder()
                .id(id)
                .name(name)
                .description(description)
                .timing(timing)
                .condition(condition)
                .effects(effects)
                .priority(priority)
                .enabled(enabled)
                .build();
    }
    
    /**
     * デフォルトのルールセットを生成
     * 8切り、革命、Jバック、5飛びなどの標準的なルールを含む
     * 
     * @return デフォルトのRuleSet
     */
    public static RuleSet createDefaultRuleSet() {
        RuleSet.Builder builder = new RuleSet.Builder()
                .id("default")
                .name("標準ルールセット")
                .description("大貧民の標準的なルール");
        
        // 8切りルール
        Rule eightCutRule = new Rule.Builder()
                .id("eight_cut")
                .name("8切り")
                .description("8が出されたら場を流す")
                .timing(RuleTiming.AFTER_CARD_PLAYED)
                .condition(new com.tus.daihinmin.rules.condition.CardContainsRankCondition(8))
                .addEffect(new com.tus.daihinmin.rules.effect.ClearFieldEffect())
                .priority(100)
                .enabled(true)
                .build();
        builder.addRule(eightCutRule);
        
        // 革命ルール
        Rule revolutionRule = new Rule.Builder()
                .id("revolution")
                .name("革命")
                .description("4枚以上出されたら革命")
                .timing(RuleTiming.AFTER_CARD_PLAYED)
                .condition(new com.tus.daihinmin.rules.condition.CardCountCondition(4, 
                    com.tus.daihinmin.rules.condition.CardCountCondition.Operator.GREATER_OR_EQUAL))
                .addEffect(new com.tus.daihinmin.rules.effect.RevolutionEffect())
                .priority(90)
                .enabled(true)
                .build();
        builder.addRule(revolutionRule);
        
        // Jバックルール
        Rule jBackRule = new Rule.Builder()
                .id("j_back")
                .name("Jバック")
                .description("Jが出されたら一時的に強弱を逆転")
                .timing(RuleTiming.ON_CARD_PLAYED)
                .condition(new com.tus.daihinmin.rules.condition.CardContainsRankCondition(11))
                .addEffect(new com.tus.daihinmin.rules.effect.JBackEffect())
                .priority(80)
                .enabled(true)
                .build();
        builder.addRule(jBackRule);

        // 5飛びルール
        Rule fiveSkipRule = new Rule.Builder()
                .id("five_skip")
                .name("5飛び")
                .description("5が出されたら次のプレイヤーをスキップ（枚数分）")
                .timing(RuleTiming.AFTER_CARD_PLAYED)
                .condition(new com.tus.daihinmin.rules.condition.CardContainsRankCondition(5))
                .addEffect(com.tus.daihinmin.rules.effect.SkipNextPlayerEffect.forRank(5))
                .priority(70)
                .enabled(true)
                .build();
        builder.addRule(fiveSkipRule);
        
          // 9リバースルール
        Rule reverseRule = new Rule.Builder()
                .id("reverse")
                .name("リバース")
                .description("9が出されたら以降場が流れるまで逆回りにする")
                .timing(RuleTiming.ON_CARD_PLAYED)
                .condition(new com.tus.daihinmin.rules.condition.CardContainsRankCondition(9))
                .addEffect(new com.tus.daihinmin.rules.effect.ReverseEffect())
                .priority(60)
                .enabled(true)
                .build();
        builder.addRule(reverseRule);
        

        // 7渡しルール
        Rule sevenPassRule = new Rule.Builder()
                .id("seven_pass")
                .name("7渡し")
                .description("7が出されたら、7の枚数分のカードを次のプレイヤーに渡す")
                .timing(RuleTiming.AFTER_CARD_PLAYED)
                .condition(new com.tus.daihinmin.rules.condition.CardContainsRankCondition(7))
                .addEffect(com.tus.daihinmin.rules.effect.GiveHandEffect.forRank(7))
                .priority(60)
                .enabled(true)
                .build();
        builder.addRule(sevenPassRule);
        
        // ジョーカー枚数を1枚に設定
        builder.jokerCount(1);
        
        return builder.build();
    }
    
    /**
     * 初心者向けルールセットを生成
     * 8切りのみを有効にしたシンプルなルールセット
     * 
     * @return 初心者向けのRuleSet
     */
    public static RuleSet createBeginnerRuleSet() {
        RuleSet.Builder builder = new RuleSet.Builder()
                .id("beginner_mode")
                .name("初心者モード")
                .description("シンプルなルールセット（8切りのみ）");
        
        // 8切りルール（有効）
        Rule eightCutRule = new Rule.Builder()
                .id("eight_cut")
                .name("8切り")
                .description("8が出されたら場を流す")
                .timing(RuleTiming.AFTER_CARD_PLAYED)
                .condition(new com.tus.daihinmin.rules.condition.CardContainsRankCondition(8))
                .addEffect(new com.tus.daihinmin.rules.effect.ClearFieldEffect())
                .priority(100)
                .enabled(true)
                .build();
        builder.addRule(eightCutRule);
        
        // 革命ルール（無効）
        Rule revolutionRule = new Rule.Builder()
                .id("revolution")
                .name("革命")
                .description("4枚以上出されたら革命")
                .timing(RuleTiming.AFTER_CARD_PLAYED)
                .condition(new com.tus.daihinmin.rules.condition.CardCountCondition(4, 
                    com.tus.daihinmin.rules.condition.CardCountCondition.Operator.GREATER_OR_EQUAL))
                .addEffect(new com.tus.daihinmin.rules.effect.RevolutionEffect())
                .priority(90)
                .enabled(false)
                .build();
        builder.addRule(revolutionRule);
        
        // Jバックルール（無効）
        Rule jBackRule = new Rule.Builder()
                .id("j_back")
                .name("Jバック")
                .description("Jが出されたら一時的に強弱を逆転")
                .timing(RuleTiming.ON_CARD_PLAYED)
                .condition(new com.tus.daihinmin.rules.condition.CardContainsRankCondition(11))
                .addEffect(new com.tus.daihinmin.rules.effect.JBackEffect())
                .priority(80)
                .enabled(false)
                .build();
        builder.addRule(jBackRule);
        
        // 5飛びルール（無効）
        Rule fiveSkipRule = new Rule.Builder()
                .id("five_skip")
                .name("5飛び")
                .description("5が出されたら次のプレイヤーをスキップ")
                .timing(RuleTiming.AFTER_CARD_PLAYED)
                .condition(new com.tus.daihinmin.rules.condition.CardContainsRankCondition(5))
                .addEffect(com.tus.daihinmin.rules.effect.SkipNextPlayerEffect.forRank(5))
                .priority(70)
                .enabled(false)
                .build();
        builder.addRule(fiveSkipRule);

         // 9リバースルール （無効）
        Rule reverseRule = new Rule.Builder()
                .id("reverse")
                .name("リバース")
                .description("9が出されたら以降場が流れるまで逆回りにする")
                .timing(RuleTiming.ON_CARD_PLAYED)
                .condition(new com.tus.daihinmin.rules.condition.CardContainsRankCondition(9))
                .addEffect(new com.tus.daihinmin.rules.effect.ReverseEffect())
                .priority(60)
                .enabled(false)
                .build();
        builder.addRule(reverseRule);
        
        return builder.build();
    }
    
    /**
     * 上級者向けルールセットを生成
     * すべての特殊ルールを有効にした上級者向けルールセット
     * 
     * @return 上級者向けのRuleSet
     */
    public static RuleSet createAdvancedRuleSet() {
        RuleSet.Builder builder = new RuleSet.Builder()
                .id("advanced_rules")
                .name("上級ルール")
                .description("すべての特殊ルールを含む上級者向けルールセット");
        
        // 8切りルール
        Rule eightCutRule = new Rule.Builder()
                .id("eight_cut")
                .name("8切り")
                .description("8が出されたら場を流す")
                .timing(RuleTiming.AFTER_CARD_PLAYED)
                .condition(new com.tus.daihinmin.rules.condition.CardContainsRankCondition(8))
                .addEffect(new com.tus.daihinmin.rules.effect.ClearFieldEffect())
                .priority(100)
                .enabled(true)
                .build();
        builder.addRule(eightCutRule);
        
        // 革命ルール
        Rule revolutionRule = new Rule.Builder()
                .id("revolution")
                .name("革命")
                .description("4枚以上出されたら革命")
                .timing(RuleTiming.AFTER_CARD_PLAYED)
                .condition(new com.tus.daihinmin.rules.condition.CardCountCondition(4, 
                    com.tus.daihinmin.rules.condition.CardCountCondition.Operator.GREATER_OR_EQUAL))
                .addEffect(new com.tus.daihinmin.rules.effect.RevolutionEffect())
                .priority(90)
                .enabled(true)
                .build();
        builder.addRule(revolutionRule);
        
        // Jバックルール
        Rule jBackRule = new Rule.Builder()
                .id("j_back")
                .name("Jバック")
                .description("Jが出されたら一時的に強弱を逆転")
                .timing(RuleTiming.ON_CARD_PLAYED)
                .condition(new com.tus.daihinmin.rules.condition.CardContainsRankCondition(11))
                .addEffect(new com.tus.daihinmin.rules.effect.JBackEffect())
                .priority(80)
                .enabled(true)
                .build();
        builder.addRule(jBackRule);
        
        // 5飛びルール
        Rule fiveSkipRule = new Rule.Builder()
                .id("five_skip")
                .name("5飛び")
                .description("5が出されたら次のプレイヤーをスキップ")
                .timing(RuleTiming.AFTER_CARD_PLAYED)
                .condition(new com.tus.daihinmin.rules.condition.CardContainsRankCondition(5))
                .addEffect(com.tus.daihinmin.rules.effect.SkipNextPlayerEffect.forRank(5))
                .priority(70)
                .enabled(true)
                .build();
        builder.addRule(fiveSkipRule);

        // 9リバースルール 
        Rule reverseRule = new Rule.Builder()
                .id("reverse")
                .name("リバース")
                .description("9が出されたら以降場が流れるまで逆回りにする")
                .timing(RuleTiming.ON_CARD_PLAYED)
                .condition(new com.tus.daihinmin.rules.condition.CardContainsRankCondition(9))
                .addEffect(new com.tus.daihinmin.rules.effect.ReverseEffect())
                .priority(60)
                .enabled(true)
                .build();
        builder.addRule(reverseRule);
        
        return builder.build();
    }
}
