package com.tus.daihinmin.controller;

import com.tus.daihinmin.dto.rules.RuleSetDto;
import com.tus.daihinmin.rules.model.RuleSet;
import com.tus.daihinmin.service.RuleService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * ルールセットを管理するREST APIコントローラー
 * クライアントからルールセットの登録・取得・削除を行う
 */
@RestController
@RequestMapping("/api/rules")
@CrossOrigin(origins = "*")
public class RuleController {
    
    private static final Logger logger = LoggerFactory.getLogger(RuleController.class);
    
    private final RuleService ruleService;
    
    public RuleController(RuleService ruleService) {
        this.ruleService = ruleService;
    }
    
    /**
     * デフォルトルールセットを取得
     * GET /api/rules/default
     * 
     * @return デフォルトルールセットの情報
     */
    @GetMapping("/default")
    public ResponseEntity<Map<String, Object>> getDefaultRuleSet() {
        logger.info("Fetching default rule set");
        
        try {
            RuleSet ruleSet = ruleService.getDefaultRuleSet();
            
            Map<String, Object> response = new HashMap<>();
            response.put("id", ruleSet.getId());
            response.put("name", ruleSet.getName());
            response.put("description", ruleSet.getDescription());
            response.put("ruleCount", ruleSet.getRuleCount());
            response.put("enabledRuleCount", ruleSet.getEnabledRuleCount());
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            logger.error("Failed to get default rule set", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to get default rule set"));
        }
    }
    
    /**
     * ルールセットを登録
     * POST /api/rules
     * 
     * @param ruleSetDto クライアントから送信されたルールセット
     * @return 登録されたルールセットの情報
     */
    @PostMapping
    public ResponseEntity<Map<String, Object>> registerRuleSet(
            @Valid @RequestBody RuleSetDto ruleSetDto) {
        
        logger.info("Registering new rule set: {}", ruleSetDto.getId());
        
        try {
            RuleSet ruleSet = ruleService.registerRuleSet(ruleSetDto);
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Rule set registered successfully");
            response.put("ruleSet", Map.of(
                    "id", ruleSet.getId(),
                    "name", ruleSet.getName(),
                    "description", ruleSet.getDescription(),
                    "ruleCount", ruleSet.getRuleCount(),
                    "enabledRuleCount", ruleSet.getEnabledRuleCount()
            ));
            
            return ResponseEntity.status(HttpStatus.CREATED).body(response);
        } catch (IllegalArgumentException e) {
            logger.error("Invalid rule set: " + ruleSetDto.getId(), e);
            return ResponseEntity.badRequest()
                    .body(Map.of("success", false, "error", e.getMessage()));
        } catch (Exception e) {
            logger.error("Failed to register rule set: " + ruleSetDto.getId(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("success", false, "error", "Internal server error"));
        }
    }
    
    /**
     * ルールセットを取得
     * GET /api/rules/{ruleSetId}
     * 
     * @param ruleSetId ルールセットID
     * @return ルールセットの情報
     */
    @GetMapping("/{ruleSetId}")
    public ResponseEntity<Map<String, Object>> getRuleSet(@PathVariable String ruleSetId) {
        logger.info("Fetching rule set: {}", ruleSetId);
        
        RuleSet ruleSet = ruleService.getRuleSet(ruleSetId);
        
        if (ruleSet == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", "Rule set not found: " + ruleSetId));
        }
        
        Map<String, Object> response = new HashMap<>();
        response.put("id", ruleSet.getId());
        response.put("name", ruleSet.getName());
        response.put("description", ruleSet.getDescription());
        response.put("ruleCount", ruleSet.getRuleCount());
        response.put("enabledRuleCount", ruleSet.getEnabledRuleCount());
        
        return ResponseEntity.ok(response);
    }
    
    /**
     * ルールセットを削除
     * DELETE /api/rules/{ruleSetId}
     * 
     * @param ruleSetId ルールセットID
     * @return 削除結果
     */
    @DeleteMapping("/{ruleSetId}")
    public ResponseEntity<Map<String, Object>> deleteRuleSet(@PathVariable String ruleSetId) {
        logger.info("Deleting rule set: {}", ruleSetId);
        
        boolean deleted = ruleService.deleteRuleSet(ruleSetId);
        
        if (deleted) {
            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "message", "Rule set deleted successfully"
            ));
        } else {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of(
                            "success", false,
                            "error", "Rule set not found or cannot be deleted"
                    ));
        }
    }
    
    /**
     * 登録されているすべてのルールセットIDを取得
     * GET /api/rules
     * 
     * @return ルールセットIDのリスト
     */
    @GetMapping
    public ResponseEntity<Map<String, Object>> getAllRuleSets() {
        logger.info("Fetching all rule set IDs");
        
        Set<String> ruleSetIds = ruleService.getAllRuleSetIds();
        
        Map<String, Object> response = new HashMap<>();
        response.put("count", ruleSetIds.size());
        response.put("ruleSetIds", ruleSetIds);
        
        return ResponseEntity.ok(response);
    }
    
    /**
     * ルールセットが存在するか確認
     * HEAD /api/rules/{ruleSetId}
     * 
     * @param ruleSetId ルールセットID
     * @return 存在する場合200、存在しない場合404
     */
    @RequestMapping(value = "/{ruleSetId}", method = RequestMethod.HEAD)
    public ResponseEntity<Void> checkRuleSetExists(@PathVariable String ruleSetId) {
        logger.debug("Checking if rule set exists: {}", ruleSetId);
        
        boolean exists = ruleService.hasRuleSet(ruleSetId);
        
        return exists ? ResponseEntity.ok().build() : ResponseEntity.notFound().build();
    }
    
    /**
     * ルールセットキャッシュをクリア（デフォルトルールセットは残す）
     * POST /api/rules/cache/clear
     * 
     * @return クリア結果
     */
    @PostMapping("/cache/clear")
    public ResponseEntity<Map<String, Object>> clearCache() {
        logger.info("Clearing rule set cache");
        
        try {
            ruleService.clearCache();
            
            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "message", "Cache cleared successfully"
            ));
        } catch (Exception e) {
            logger.error("Failed to clear cache", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of(
                            "success", false,
                            "error", "Failed to clear cache"
                    ));
        }
    }
}