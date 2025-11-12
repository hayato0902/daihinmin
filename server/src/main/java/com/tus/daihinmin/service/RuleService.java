package com.tus.daihinmin.service;

import com.tus.daihinmin.dto.rules.RuleSetDto;
import com.tus.daihinmin.rules.model.RuleSet;
import com.tus.daihinmin.rules.parser.RuleParser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * ルールセットを管理するサービス
 * ルールセットの登録、取得、削除などのビジネスロジックを担当
 */
@Service
public class RuleService {
    
    private static final Logger logger = LoggerFactory.getLogger(RuleService.class);
    private static final String DEFAULT_RULESET_ID = "default";
    
    private final RuleParser ruleParser;
    private final Map<String, RuleSet> ruleSetCache = new ConcurrentHashMap<>();
    
    public RuleService(RuleParser ruleParser) {
        this.ruleParser = ruleParser;
        // デフォルトルールセットを初期化
        initializeDefaultRuleSet();
    }
    
    /**
     * デフォルトルールセットを初期化
     * 基本的な3つのルールセット（default, beginner_mode, advanced_rules）を自動的にロードする
     */
    private void initializeDefaultRuleSet() {
        try {
            // デフォルトルールセット
            RuleSet defaultRuleSet = RuleParser.createDefaultRuleSet();
            ruleSetCache.put(DEFAULT_RULESET_ID, defaultRuleSet);
            logger.info("Default rule set initialized: {}", defaultRuleSet.getName());
            
            // 初心者モードルールセット
            RuleSet beginnerRuleSet = RuleParser.createBeginnerRuleSet();
            ruleSetCache.put(beginnerRuleSet.getId(), beginnerRuleSet);
            logger.info("Beginner rule set initialized: {}", beginnerRuleSet.getName());
            
            // 上級ルールセット
            RuleSet advancedRuleSet = RuleParser.createAdvancedRuleSet();
            ruleSetCache.put(advancedRuleSet.getId(), advancedRuleSet);
            logger.info("Advanced rule set initialized: {}", advancedRuleSet.getName());
            
        } catch (Exception e) {
            logger.error("Failed to initialize default rule sets", e);
        }
    }
    
    /**
     * ルールセットを登録
     * 
     * @param ruleSetDto クライアントから送信されたルールセットDTO
     * @return 登録されたRuleSet
     */
    public RuleSet registerRuleSet(RuleSetDto ruleSetDto) {
        logger.info("Registering rule set: {}", ruleSetDto.getId());
        
        try {
            // DTOからRuleSetオブジェクトに変換
            RuleSet ruleSet = ruleParser.parseRuleSetFromDto(ruleSetDto);
            
            // キャッシュに保存
            ruleSetCache.put(ruleSet.getId(), ruleSet);
            
            logger.info("Rule set registered successfully: {} ({} rules)", 
                    ruleSet.getName(), ruleSet.getRuleCount());
            
            return ruleSet;
        } catch (Exception e) {
            logger.error("Failed to register rule set: " + ruleSetDto.getId(), e);
            throw new IllegalArgumentException("Invalid rule set: " + e.getMessage(), e);
        }
    }
    
    /**
     * ルールセットを取得
     * 
     * @param ruleSetId ルールセットID
     * @return RuleSet（存在しない場合はnull）
     */
    public RuleSet getRuleSet(String ruleSetId) {
        RuleSet ruleSet = ruleSetCache.get(ruleSetId);
        
        if (ruleSet == null) {
            logger.warn("Rule set not found: {}", ruleSetId);
        }
        
        return ruleSet;
    }
    
    /**
     * デフォルトルールセットを取得
     * 
     * @return デフォルトのRuleSet
     */
    public RuleSet getDefaultRuleSet() {
        RuleSet defaultRuleSet = ruleSetCache.get(DEFAULT_RULESET_ID);
        
        if (defaultRuleSet == null) {
            // キャッシュにない場合は再初期化
            logger.warn("Default rule set not found in cache, reinitializing...");
            initializeDefaultRuleSet();
            defaultRuleSet = ruleSetCache.get(DEFAULT_RULESET_ID);
        }
        
        return defaultRuleSet;
    }
    
    /**
     * ルールセットが存在するか確認
     * 
     * @param ruleSetId ルールセットID
     * @return 存在する場合true
     */
    public boolean hasRuleSet(String ruleSetId) {
        return ruleSetCache.containsKey(ruleSetId);
    }
    
    /**
     * ルールセットを削除
     * 
     * @param ruleSetId ルールセットID
     * @return 削除に成功した場合true
     */
    public boolean deleteRuleSet(String ruleSetId) {
        // 基本ルールセット（default, beginner_mode, advanced_rules）は削除できない
        if (DEFAULT_RULESET_ID.equals(ruleSetId) || 
            "beginner_mode".equals(ruleSetId) || 
            "advanced_rules".equals(ruleSetId)) {
            logger.warn("Cannot delete built-in rule set: {}", ruleSetId);
            return false;
        }
        
        RuleSet removed = ruleSetCache.remove(ruleSetId);
        
        if (removed != null) {
            logger.info("Rule set deleted: {}", ruleSetId);
            return true;
        } else {
            logger.warn("Rule set not found for deletion: {}", ruleSetId);
            return false;
        }
    }
    
    /**
     * 登録されているルールセットの数を取得
     * 
     * @return ルールセット数
     */
    public int getRuleSetCount() {
        return ruleSetCache.size();
    }
    
    /**
     * すべてのルールセットIDを取得
     * 
     * @return ルールセットIDのリスト
     */
    public java.util.Set<String> getAllRuleSetIds() {
        return ruleSetCache.keySet();
    }
    
    /**
     * ルールセットキャッシュをクリア（基本ルールセットは残す）
     */
    public void clearCache() {
        RuleSet defaultRuleSet = ruleSetCache.get(DEFAULT_RULESET_ID);
        RuleSet beginnerRuleSet = ruleSetCache.get("beginner_mode");
        RuleSet advancedRuleSet = ruleSetCache.get("advanced_rules");
        ruleSetCache.clear();
        
        if (defaultRuleSet != null && beginnerRuleSet != null && advancedRuleSet != null) {
            ruleSetCache.put(DEFAULT_RULESET_ID, defaultRuleSet);
            ruleSetCache.put("beginner_mode", beginnerRuleSet);
            ruleSetCache.put("advanced_rules", advancedRuleSet);
        } else {
            initializeDefaultRuleSet();
        }
        
        logger.info("Rule set cache cleared (basic rule sets preserved)");
    }
}