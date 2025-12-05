package com.tus.daihinmin.rules.parser;

import com.tus.daihinmin.rules.effect.*;
import java.util.Map;

/**
 * 効果オブジェクトを生成するファクトリクラス
 * JSONデータから適切なEffectインスタンスを作成する
 */
public class EffectFactory {
    
    /**
     * JSONマップから効果オブジェクトを生成
     * 
     * @param effectData 効果のJSONデータ
     * @return 生成された効果オブジェクト
     * @throws IllegalArgumentException 不正な効果タイプの場合
     */
    public static Effect createEffect(Map<String, Object> effectData) {
        if (effectData == null || effectData.isEmpty()) {
            throw new IllegalArgumentException("Effect data cannot be null or empty");
        }
        
        String type = (String) effectData.get("type");
        if (type == null) {
            throw new IllegalArgumentException("Effect type is required");
        }
        
        switch (type.toUpperCase()) {
            case "CLEAR_FIELD":
                return new ClearFieldEffect();
                
            case "REVOLUTION":
                return new RevolutionEffect();
                
            case "SKIP_NEXT_PLAYER":
                return createSkipNextPlayerEffect(effectData);

            case "GIVE_HAND":
                return createGiveHandEffect(effectData);
                
            case "J_BACK":
                return new JBackEffect();

            case "REVERSE":
                return new ReverseEffect();
                
            default:
                throw new IllegalArgumentException("Unknown effect type: " + type);
        }
    }

    /**
     * GiveHandEffectを生成
     */
    private static GiveHandEffect createGiveHandEffect(Map<String, Object> data) {
        Object keyObj = data.get("countDataKey");
        if (keyObj == null) {
            throw new IllegalArgumentException("countDataKey is required for GIVE_HAND effect");
        }
        String countDataKey = keyObj.toString();
        int defaultCount = 1;
        if (data.containsKey("defaultCount")) {
            defaultCount = parseInteger(data.get("defaultCount"));
        }
        return new GiveHandEffect(countDataKey, defaultCount);
    }
    
    /**
     * SkipNextPlayerEffectを生成
     */
    private static SkipNextPlayerEffect createSkipNextPlayerEffect(Map<String, Object> data) {
        Object countDataKeyObj = data.get("countDataKey");
        if (countDataKeyObj != null) {
            String countDataKey = countDataKeyObj.toString();
            int defaultCount = 1;
            if (data.containsKey("defaultCount")) {
                defaultCount = parseInteger(data.get("defaultCount"));
            }
            if (defaultCount < 1) {
                throw new IllegalArgumentException("defaultCount must be at least 1, got: " + defaultCount);
            }
            return new SkipNextPlayerEffect(countDataKey, defaultCount);
        }

        Object rankObj = data.get("rank");
        if (rankObj != null) {
            int rank = parseInteger(rankObj);
            if (rank < 1) {
                throw new IllegalArgumentException("rank must be positive, got: " + rank);
            }
            int defaultCount = 1;
            if (data.containsKey("defaultCount")) {
                defaultCount = parseInteger(data.get("defaultCount"));
            }
            if (defaultCount < 1) {
                throw new IllegalArgumentException("defaultCount must be at least 1, got: " + defaultCount);
            }
            return SkipNextPlayerEffect.forRank(rank, defaultCount);
        }

        // skipCountパラメータを取得（オプショナル、デフォルトは1）
        Object skipCountObj = data.get("skipCount");
        
        if (skipCountObj == null) {
            return new SkipNextPlayerEffect();
        }
        
        int skipCount = parseInteger(skipCountObj);
        
        if (skipCount < 1) {
            throw new IllegalArgumentException("skipCount must be at least 1, got: " + skipCount);
        }
        
        return new SkipNextPlayerEffect(skipCount);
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
