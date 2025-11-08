package com.tus.daihinmin.rules.parser;

import com.tus.daihinmin.rules.condition.*;
import com.tus.daihinmin.rules.condition.CardCountCondition.Operator;
import java.util.Map;

/**
 * 条件オブジェクトを生成するファクトリクラス
 * JSONデータから適切なConditionインスタンスを作成する
 */
public class ConditionFactory {
    
    /**
     * JSONマップから条件オブジェクトを生成
     * 
     * @param conditionData 条件のJSONデータ
     * @return 生成された条件オブジェクト
     * @throws IllegalArgumentException 不正な条件タイプの場合
     */
    public static Condition createCondition(Map<String, Object> conditionData) {
        if (conditionData == null || conditionData.isEmpty()) {
            return new AlwaysTrueCondition();
        }
        
        String type = (String) conditionData.get("type");
        if (type == null) {
            throw new IllegalArgumentException("Condition type is required");
        }
        
        switch (type.toUpperCase()) {
            case "CARD_CONTAINS_RANK":
                return createCardContainsRankCondition(conditionData);
                
            case "CARD_COUNT":
                return createCardCountCondition(conditionData);
                
            case "ALWAYS_TRUE":
                return new AlwaysTrueCondition();
                
            default:
                throw new IllegalArgumentException("Unknown condition type: " + type);
        }
    }
    
    /**
     * CardContainsRankConditionを生成
     */
    private static CardContainsRankCondition createCardContainsRankCondition(
            Map<String, Object> data) {
        
        Object rankObj = data.get("rank");
        if (rankObj == null) {
            throw new IllegalArgumentException("rank is required for CARD_CONTAINS_RANK condition");
        }
        
        int rank = parseInteger(rankObj);
        
        if (rank < 3 || rank > 15) {
            throw new IllegalArgumentException("rank must be between 3 and 15, got: " + rank);
        }
        
        return new CardContainsRankCondition(rank);
    }
    
    /**
     * CardCountConditionを生成
     */
    private static CardCountCondition createCardCountCondition(Map<String, Object> data) {
        Object countObj = data.get("count");
        if (countObj == null) {
            throw new IllegalArgumentException("count is required for CARD_COUNT condition");
        }
        
        int count = parseInteger(countObj);
        
        // オペレータの取得（オプショナル、デフォルトはEQUAL）
        String operatorStr = (String) data.get("operator");
        Operator operator = Operator.EQUAL;
        
        if (operatorStr != null) {
            operator = parseOperator(operatorStr);
        }
        
        return new CardCountCondition(count, operator);
    }
    
    /**
     * 文字列から比較演算子を解析
     */
    private static Operator parseOperator(String operatorStr) {
        switch (operatorStr.toUpperCase()) {
            case "EQUAL":
            case "==":
            case "EQ":
                return Operator.EQUAL;
                
            case "GREATER_THAN":
            case ">":
            case "GT":
                return Operator.GREATER_THAN;
                
            case "GREATER_OR_EQUAL":
            case ">=":
            case "GTE":
                return Operator.GREATER_OR_EQUAL;
                
            case "LESS_THAN":
            case "<":
            case "LT":
                return Operator.LESS_THAN;
                
            case "LESS_OR_EQUAL":
            case "<=":
            case "LTE":
                return Operator.LESS_OR_EQUAL;
                
            default:
                throw new IllegalArgumentException("Unknown operator: " + operatorStr);
        }
    }
    
    /**
     * オブジェクトをintに変換
     */
    private static int parseInteger(Object obj) {
        if (obj instanceof Integer) {
            return (Integer) obj;
        } else if (obj instanceof Number) {
            return ((Number) obj).intValue();
        } else if (obj instanceof String) {
            try {
                return Integer.parseInt((String) obj);
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("Invalid integer value: " + obj, e);
            }
        } else {
            throw new IllegalArgumentException("Cannot convert to integer: " + obj);
        }
    }
}