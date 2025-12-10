package com.tus.daihinmin.engine;

/**
 * トランプカード
 */
public class Card {
    
    public enum Suit {
        SPADES("S", "♠"),
        HEARTS("H", "♥"),
        DIAMONDS("D", "♦"),
        CLUBS("C", "♣");
        
        private final String code;
        private final String symbol;
        
        Suit(String code, String symbol) {
            this.code = code;
            this.symbol = symbol;
        }
        
        public String getCode() { return code; }
        public String getSymbol() { return symbol; }
        
        public static Suit fromCode(String code) {
            for (Suit suit : values()) {
                if (suit.code.equals(code)) {
                    return suit;
                }
            }
            throw new IllegalArgumentException("Invalid suit code: " + code);
        }
    }
    
    public enum Rank {
        THREE(3, "3"),
        FOUR(4, "4"),
        FIVE(5, "5"),
        SIX(6, "6"),
        SEVEN(7, "7"),
        EIGHT(8, "8"),
        NINE(9, "9"),
        TEN(10, "T"),
        JACK(11, "J"),
        QUEEN(12, "Q"),
        KING(13, "K"),
        ACE(14, "A"),
        TWO(15, "2"),  // 大富豪では2が最強
        JOKER(16, "X");  // ワイルドカード
        
        private final int value;
        private final String code;
        
        Rank(int value, String code) {
            this.value = value;
            this.code = code;
        }
        
        public int getValue() { return value; }
        public String getCode() { return code; }
        
        public static Rank fromCode(String code) {
            for (Rank rank : values()) {
                if (rank.code.equals(code)) {
                    return rank;
                }
            }
            throw new IllegalArgumentException("Invalid rank code: " + code);
        }
    }
    
    private final Suit suit;
    private final Rank rank;
    private Rank substituteRank; // ジョーカーの代替ランク
    
    public Card(Suit suit, Rank rank) {
        this.suit = suit;
        this.rank = rank;
        this.substituteRank = null;
    }
    
    public Suit getSuit() { return suit; }
    public Rank getRank() { return rank; }
    public Rank getSubstituteRank() { return substituteRank; }
    public void setSubstituteRank(Rank substituteRank) { this.substituteRank = substituteRank; }
    
    /**
     * このカードがジョーカーで代替ランクが設定されているか
     */
    public boolean isJokerWithSubstitute() {
        return rank == Rank.JOKER && substituteRank != null;
    }
    
    /**
     * カードの文字列表現（例: "AS" = エースのスペード、"JK" = ジョーカー）
     */
    @Override
    public String toString() {
        // ジョーカーはスート不要
        if (rank == Rank.JOKER) {
            return "JK";
        }
        return rank.getCode() + suit.getCode();
    }
    
    /**
     * 文字列からカードを作成（例: "AS" → エースのスペード、"JK" → ジョーカー）
     */
    public static Card fromString(String cardStr) {
        if (cardStr == null || cardStr.length() < 2) {
            throw new IllegalArgumentException("Invalid card string: " + cardStr);
        }
        
        // ジョーカー判定（"JK", "JOKER", "*", "X" など）
        if (cardStr.equals("JK") || cardStr.equals("JOKER") || cardStr.equals("*") || cardStr.equals("X")) {
            return new Card(null, Rank.JOKER);
        }
        
        // ジョーカーの代替指定 "JK:8" のような形式
        if (cardStr.startsWith("JK:") || cardStr.startsWith("JOKER:")) {
            String[] parts = cardStr.split(":");
            if (parts.length == 2) {
                Card joker = new Card(null, Rank.JOKER);
                joker.setSubstituteRank(Rank.fromCode(parts[1]));
                return joker;
            }
        }
        
        // 通常のカード: 最後の文字がスート、それ以前がランク
        String rankCode = cardStr.substring(0, cardStr.length() - 1);
        String suitCode = cardStr.substring(cardStr.length() - 1);
        
        return new Card(Suit.fromCode(suitCode), Rank.fromCode(rankCode));
    }
    
    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        Card card = (Card) obj;
        // ジョーカーはランクだけで判定（スート不要）
        if (rank == Rank.JOKER && card.rank == Rank.JOKER) return true;
        return suit == card.suit && rank == card.rank;
    }
    
    @Override
    public int hashCode() {
        // ジョーカーはスート無関係
        if (rank == Rank.JOKER) {
            return rank.hashCode();
        }
        return suit.hashCode() * 31 + rank.hashCode();
    }
}