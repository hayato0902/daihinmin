package com.tus.daihinmin.rules.timing;

/**
 * ルールが発動するタイミングを定義するenum
 */
public enum RuleTiming {
    /**
     * カードを出した時
     */
    ON_CARD_PLAYED("ON_CARD_PLAYED"),
    
    /**
     * カードを出した直後
     */
    AFTER_CARD_PLAYED("AFTER_CARD_PLAYED"),
    
    /**
     * パスをした時
     */
    ON_PASS("ON_PASS"),
    
    /**
     * ターン開始時
     */
    ON_TURN_START("ON_TURN_START"),
    
    /**
     * ターン終了時
     */
    ON_TURN_END("ON_TURN_END"),
    
    /**
     * 場が流れた時
     */
    ON_FIELD_CLEARED("ON_FIELD_CLEARED"),
    
    /**
     * ゲーム開始時
     */
    ON_GAME_START("ON_GAME_START"),
    
    /**
     * プレイヤーが上がった時
     */
    ON_PLAYER_FINISHED("ON_PLAYER_FINISHED");
    
    private final String code;
    
    RuleTiming(String code) {
        this.code = code;
    }
    
    public String getCode() {
        return code;
    }
    
    /**
     * コードからRuleTimingを取得
     */
    public static RuleTiming fromCode(String code) {
        for (RuleTiming timing : values()) {
            if (timing.code.equalsIgnoreCase(code)) {
                return timing;
            }
        }
        throw new IllegalArgumentException("Invalid timing code: " + code);
    }
}