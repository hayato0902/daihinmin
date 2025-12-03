package com.tus.daihinmin.rules;

public class GameRule {
    private boolean enableEightCut;
    private boolean enableRevolution;
    private boolean enableJBack;
    private boolean enableSequence;
    private boolean enableFiveSkip;
    private boolean enableReverse;
    private boolean enableSevenPass;
    //private boolean enableSpade3Back; // 例：今後追加するかも

    public GameRule() {
        // デフォルト設定（全部ONなど）
        this.enableEightCut = true;
        this.enableRevolution = true;
        this.enableJBack = true;
        this.enableSequence = true;
        this.enableReverse = true;
        this.enableSevenPass = true;
    }

    // ゲッター・セッター
    public boolean isEnableEightCut() { return enableEightCut; }
    public void setEnableEightCut(boolean enableEightCut) { this.enableEightCut = enableEightCut; }

    public boolean isEnableRevolution() { return enableRevolution; }
    public void setEnableRevolution(boolean enableRevolution) { this.enableRevolution = enableRevolution; }

    public boolean isEnableJBack() { return enableJBack; }
    public void setEnableJBack(boolean enableJBack) { this.enableJBack = enableJBack; }

    public boolean isEnableSequence() { return enableSequence; }
    public void setEnableSequence(boolean enableSequence) { this.enableSequence = enableSequence; }

    public boolean isEnableFiveSkip() { return enableFiveSkip; }
    public void setEnableFiveSkip(boolean enableFiveSkip) { this.enableFiveSkip = enableFiveSkip; }
    
    public boolean isEnableReverse() { return enableReverse; }
    public void setEnableReverse(boolean enableReverse) { this.enableReverse = enableReverse; }

    public boolean isEnableSevenPass() { return enableSevenPass; }
    public void setEnableSevenPass(boolean enableSevenPass) { this.enableSevenPass = enableSevenPass; }
}
