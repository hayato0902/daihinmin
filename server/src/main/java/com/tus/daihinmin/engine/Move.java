package com.tus.daihinmin.engine;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 大富豪の手（プレイする出し方）
 */
public class Move {
    
    public enum Type {
        SINGLE,     // 単体
        PAIR,       // ペア
        TRIPLE,     // 三枚
        QUADRUPLE,  // 四枚（革命）
        SEQUENCE    // 階段
    }
    
    private final Type type;
    private final List<Card> cards;
    private final boolean isRevolution;
    
    public Move(Type type, List<Card> cards) {
        this.type = type;
        this.cards = new ArrayList<>(cards);
        this.isRevolution = (type == Type.QUADRUPLE) || 
                           (type == Type.SEQUENCE && cards.size() >= 5);
        
        // カードをソート（強い順）
        Collections.sort(this.cards, (a, b) -> 
            Integer.compare(b.getRank().getValue(), a.getRank().getValue()));
    }
    
    /**
     * 文字列からMoveを作成
     * 例: "SINGLE:AS", "PAIR:3H,3S", "SEQUENCE:3H,4S,5D,6C,7H"
     */
    public static Move fromString(String moveStr) {
        if (moveStr == null || moveStr.trim().isEmpty()) {
            throw new IllegalArgumentException("Move string cannot be empty");
        }
        
        String[] parts = moveStr.split(":");
        if (parts.length != 2) {
            throw new IllegalArgumentException("Invalid move format: " + moveStr);
        }
        
        Type type = Type.valueOf(parts[0].toUpperCase());
        String[] cardStrs = parts[1].split(",");
        
        List<Card> cards = new ArrayList<>();
        for (String cardStr : cardStrs) {
            cards.add(Card.fromString(cardStr.trim()));
        }
        
        return new Move(type, cards);
    }
    
    /**
     * この手が有効かチェック
     */
    public boolean isValid() {
        if (cards.isEmpty()) return false;
        
        switch (type) {
            case SINGLE:
                return cards.size() == 1;
            case PAIR:
                return cards.size() == 2 && 
                       cards.get(0).getRank() == cards.get(1).getRank();
            case TRIPLE:
                return cards.size() == 3 && 
                       cards.stream().allMatch(c -> c.getRank() == cards.get(0).getRank());
            case QUADRUPLE:
                return cards.size() == 4 && 
                       cards.stream().allMatch(c -> c.getRank() == cards.get(0).getRank());
            case SEQUENCE:
                return isValidSequence();
        }
        return false;
    }
    
    /**
     * 階段として有効かチェック
     */
    private boolean isValidSequence() {
        if (cards.size() < 3) return false;
        
        // ランクの値でソート
        List<Integer> ranks = cards.stream()
                .map(c -> c.getRank().getValue())
                .sorted()
                .collect(Collectors.toList());
        
        // 連続しているかチェック
        for (int i = 1; i < ranks.size(); i++) {
            if (ranks.get(i) != ranks.get(i-1) + 1) {
                return false;
            }
        }
        
        return true;
    }
    
    /**
     * この手が他の手より強いかチェック
     */
    public boolean isStrongerThan(Move other, boolean revolutionActive) {
        if (other == null) return true;
        
        // タイプが違う場合は比較不可
        if (this.type != other.type || this.cards.size() != other.cards.size()) {
            return false;
        }
        
        int thisRank = getHighestRankValue();
        int otherRank = other.getHighestRankValue();
        
        if (revolutionActive) {
            return thisRank < otherRank;  // 革命時は弱い方が勝ち
        } else {
            return thisRank > otherRank;  // 通常時は強い方が勝ち
        }
    }
    
    /**
     * この手が他の手より強いかチェック（Jバック効果考慮版）
     */
    public boolean isStrongerThan(Move other, boolean revolutionActive, boolean jBackActive) {
        if (other == null) return true;
        
        // タイプが違う場合は比較不可
        if (this.type != other.type || this.cards.size() != other.cards.size()) {
            return false;
        }
        
        int thisRank = getHighestRankValue();
        int otherRank = other.getHighestRankValue();
        
        // Jバック効果（revolutionActiveの効果を反転）
        boolean effectiveRevolution = jBackActive ? !revolutionActive : revolutionActive;
        
        // 革命中は強さが逆転
        if (effectiveRevolution) {
            return thisRank < otherRank;
        } else {
            return thisRank > otherRank;
        }
    }

    /**
     * 最も強いランクの値を取得
     */
    public int getHighestRankValue() {
        return cards.stream()
                .mapToInt(c -> c.getRank().getValue())
                .max()
                .orElse(0);
    }
    
    public Type getType() { return type; }
    public List<Card> getCards() { return new ArrayList<>(cards); }
    public boolean isRevolution() { return isRevolution; }
    // ===== [7渡し] ここから追記（Move.java） =====

    /** この手に 7 が含まれるか */
    public boolean hasSeven() {
        return cards.stream().anyMatch(c -> c.getRank() == Card.Rank.SEVEN);
    }

    /** この手に含まれる 7 の枚数 */
    public int countSevens() {
        return (int) cards.stream()
                .filter(c -> c.getRank() == Card.Rank.SEVEN)
                .count();
    }

// ===== [7渡し] ここまで追記（Move.java） =====


    @Override
    public String toString() {
        String cardStr = cards.stream()
                .map(Card::toString)
                .collect(Collectors.joining(","));
        return type.name() + ":" + cardStr;
    }
}