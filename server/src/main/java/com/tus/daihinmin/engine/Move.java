package com.tus.daihinmin.engine;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

import com.tus.daihinmin.engine.Card.Suit;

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
    
    public Move(List<Card> cards) {
    this.cards = new ArrayList<>(cards);
    this.type = determineType(cards);
    this.isRevolution = (type == Type.QUADRUPLE) || 
                        (type == Type.SEQUENCE && cards.size() >= 4);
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
    List<Card> cards;

    if (parts.length == 2) {
        // 明示的なタイプ指定あり
        String[] cardStrs = parts[1].split(",");
        cards = Arrays.stream(cardStrs)
                      .map(s -> Card.fromString(s.trim()))
                      .collect(Collectors.toList());
        return new Move(cards);
    } else {
        // タイプ指定なし → カード構成から判定
        String[] cardStrs = moveStr.split(",");
        cards = Arrays.stream(cardStrs)
                      .map(s -> Card.fromString(s.trim()))
                      .collect(Collectors.toList());
        return new Move(cards); // ← typeを自動判定するコンストラクタ
    }
}

    /**
     * カード構成からタイプを判定
     */
    private Type determineType(List<Card> cards) {
        int n = cards.size();
        if (n == 1) return Type.SINGLE;

        // ジョーカーをワイルドカードとして扱うため、まずジョーカー数と非ジョーカーカードを分離
        long jokers = cards.stream().filter(c -> c.getRank() == Card.Rank.JOKER).count();
        List<Card> nonJokers = cards.stream().filter(c -> c.getRank() != Card.Rank.JOKER).collect(java.util.stream.Collectors.toList());

        // ペア/トリプル/クアドラプルの判定: 非ジョーカーが同ランクで、ジョーカーで埋められる
        if (n >= 2 && n <= 4) {
            if (nonJokers.isEmpty()) {
                // すべてジョーカー -> 何でも可能だが、サイズに応じてセットとみなす
                if (n == 2) return Type.PAIR;
                if (n == 3) return Type.TRIPLE;
                if (n == 4) return Type.QUADRUPLE;
            } else {
                boolean sameRank = nonJokers.stream().allMatch(c -> c.getRank() == nonJokers.get(0).getRank());
                if (sameRank) {
                    // ジョーカーで残りを満たせばセットになる
                    if (nonJokers.size() + jokers == n) {
                        if (n == 2) return Type.PAIR;
                        if (n == 3) return Type.TRIPLE;
                        if (n == 4) return Type.QUADRUPLE;
                    }
                }
            }
        }

        // 階段判定（ジョーカーを穴埋めとして扱う）
        if (isValidSequence(cards)) return Type.SEQUENCE;

        throw new IllegalArgumentException("不正なカード構成です");
    }

    /**
     * 指定ランクのカード枚数をカウント
     */
    public int countRank(Card.Rank rank) {
        if (rank == null) {
            return 0;
        }
        int count = 0;
        for (Card card : cards) {
            if (card.getRank() == rank) {
                count++;
            }
        }
        return count;
    }

    /**
     * 7を含む枚数
     */
    public int countSevens() {
        return countRank(Card.Rank.SEVEN);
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
                if (cards.size() != 2) return false;
                return canFormSet(cards, 2);
            case TRIPLE:
                if (cards.size() != 3) return false;
                return canFormSet(cards, 3);
            case QUADRUPLE:
                if (cards.size() != 4) return false;
                return canFormSet(cards, 4);
            case SEQUENCE:
                return isValidSequence(cards);
        }
        return false;
    }

    // 指定サイズのセット（ペア/トリプル/四つ子）をジョーカーを使って作れるか
    private boolean canFormSet(List<Card> cards, int size) {
        long jokers = cards.stream().filter(c -> c.getRank() == Card.Rank.JOKER).count();
        List<Card> nonJokers = cards.stream().filter(c -> c.getRank() != Card.Rank.JOKER).collect(java.util.stream.Collectors.toList());
        if (nonJokers.isEmpty()) return true; // すべてジョーカーで埋められる
        boolean sameRank = nonJokers.stream().allMatch(c -> c.getRank() == nonJokers.get(0).getRank());
        return sameRank && (nonJokers.size() + jokers == size);
    }
    
    /**
     * 階段として有効かチェック
     */
    private boolean isValidSequence(List<Card> cards) {
    int n = cards.size();
    if (n < 3) return false;

    long jokers = cards.stream().filter(c -> c.getRank() == Card.Rank.JOKER).count();
    List<Card> nonJokers = cards.stream().filter(c -> c.getRank() != Card.Rank.JOKER).collect(java.util.stream.Collectors.toList());

    // 非ジョーカーのスートは一致している必要がある（非ジョーカーが存在する場合）
    if (!nonJokers.isEmpty()) {
        Card.Suit suit = nonJokers.get(0).getSuit();
        for (Card c : nonJokers) {
            if (c.getSuit() != suit) return false;
        }
    }

    // 非ジョーカーのランク集合を取得
    java.util.Set<Integer> nonRanks = nonJokers.stream().map(c -> c.getRank().getValue()).collect(java.util.stream.Collectors.toSet());

    // 試行: 連続列の開始位置を可能な範囲で走査して、非ジョーカーがその列に含まれるかを確認
    int minStart = 3; // THREE
    int maxStart = Card.Rank.TWO.getValue() - (n - 1); // 最大開始値

    for (int start = minStart; start <= maxStart; start++) {
        java.util.Set<Integer> window = new java.util.HashSet<>();
        for (int i = 0; i < n; i++) window.add(start + i);

        if (window.containsAll(nonRanks)) {
            // 非ジョーカーのランクはこのウィンドウに含まれる -> ジョーカーで穴埋め可能
            return true;
        }
    }

    return false;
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
        // ジョーカーを任意に割り当てて最も有利になるランク値を返す
        long jokers = cards.stream().filter(c -> c.getRank() == Card.Rank.JOKER).count();
        List<Card> nonJokers = cards.stream().filter(c -> c.getRank() != Card.Rank.JOKER).collect(java.util.stream.Collectors.toList());
        int n = cards.size();

        // 単体のジョーカーは最強（JOKER.getValue() = 16）
        if (n == 1 && jokers == 1) {
            return Card.Rank.JOKER.getValue();
        }

        // セット（同ランク）として評価できる場合は、そのランクを返す（非ジョーカーがいればそのランク、なければ TWO）
        boolean canBeSet = false;
        if (n >= 2 && n <= 4) {
            if (nonJokers.isEmpty()) {
                canBeSet = true;
            } else {
                boolean sameRank = nonJokers.stream().allMatch(c -> c.getRank() == nonJokers.get(0).getRank());
                if (sameRank && nonJokers.size() + jokers == n) canBeSet = true;
            }
        }

        if (canBeSet) {
            if (nonJokers.isEmpty()) return Card.Rank.TWO.getValue();
            return nonJokers.get(0).getRank().getValue();
        }

        // 階段として扱う場合: ジョーカーを最大の端に割り当てて最も高い終端値を返す
        // 非ジョーカーのランク集合
        java.util.Set<Integer> nonRanks = nonJokers.stream().map(c -> c.getRank().getValue()).collect(java.util.stream.Collectors.toSet());
        int bestEnd = 0;
        int minStart = 3;
        int maxStart = Card.Rank.TWO.getValue() - (n - 1);
        for (int start = minStart; start <= maxStart; start++) {
            java.util.Set<Integer> window = new java.util.HashSet<>();
            for (int i = 0; i < n; i++) window.add(start + i);
            if (window.containsAll(nonRanks)) {
                bestEnd = Math.max(bestEnd, start + n - 1);
            }
        }

        if (bestEnd > 0) return bestEnd;

        // フォールバック: 最大の非ジョーカー値（ジョーカーがいればJOKER値を返す）
        if (jokers > 0) return Card.Rank.JOKER.getValue();
        return nonJokers.stream().mapToInt(c -> c.getRank().getValue()).max().orElse(0);
    }
    
    public Type getType() { return type; }
    public List<Card> getCards() { return new ArrayList<>(cards); }
    public boolean isRevolution() { return isRevolution; } 
    
    @Override
    public String toString() {
        String cardStr = cards.stream()
                .map(Card::toString)
                .collect(Collectors.joining(","));
        return type.name() + ":" + cardStr;
    }
}