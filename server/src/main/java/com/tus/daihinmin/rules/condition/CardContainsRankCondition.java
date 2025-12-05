package com.tus.daihinmin.rules.condition;

import com.tus.daihinmin.engine.Card;
import com.tus.daihinmin.rules.context.RuleContext;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 出されたカードに特定のランク（数字）が含まれているかを判定する条件
 * 例: 8切りルールの条件として「8が含まれている」
 * 
 * このConditionは、指定されたランクの枚数をカウントし、
 * RuleContextに保存します。Effectはこの情報を使用できます。
 * データキー: "card_count_rank_[ランク番号]"
 * 
 * ジョーカーが代替カードとして出された場合も考慮し、
 * 推定ランクとしてカウントします。
 */
public class CardContainsRankCondition implements Condition {
    private static final Logger logger = LoggerFactory.getLogger(CardContainsRankCondition.class);
    private final int rank;
    
    /**
     * コンストラクタ
     * 
     * @param rank チェックするランクの値（3-15）
     */
    public CardContainsRankCondition(int rank) {
        this.rank = rank;
    }
    
    @Override
    public boolean evaluate(RuleContext context) {
        if (context.getPlayedCards() == null || context.getPlayedCards().isEmpty()) {
            return false;
        }
        
        // 出されたカードの中に指定されたランクが何枚含まれているかカウント
        int count = 0;
        List<Card> playedCards = context.getPlayedCards();
        
        for (Card card : playedCards) {
            if (card.getRank().getValue() == rank) {
                count++;
            }
        }
        
        // ジョーカーの代替ランク推定: ジョーカーがこの条件のランクとして出された可能性を考慮
        long jokerCount = playedCards.stream()
            .filter(c -> c.getRank() == Card.Rank.JOKER).count();
        
        if (jokerCount > 0) {
            // 出されたカードが単体または同ランクセットの場合、ジョーカーも同じランク扱い
            List<Card> nonJokers = playedCards.stream()
                .filter(c -> c.getRank() != Card.Rank.JOKER)
                .collect(Collectors.toList());
            
            // ジョーカーがこのランクの代替として機能しているか判定
            if (nonJokers.isEmpty()) {
                // すべてジョーカー: 条件のランクとして機能可能
                count += (int) jokerCount;
                logger.debug("ジョーカーのみで構成: rank={} として扱う (jokerCount={})", rank, jokerCount);
            } else {
                // 非ジョーカーのランクを確認
                Set<Integer> uniqueRanks = nonJokers.stream()
                    .map(c -> c.getRank().getValue())
                    .collect(Collectors.toSet());
                
                // 非ジョーカーが全て同じランク且つそれが指定ランクと一致する場合
                if (uniqueRanks.size() == 1 && uniqueRanks.contains(rank)) {
                    count += (int) jokerCount;
                    logger.debug("ジョーカーが代替カードとして機能: rank={}, jokerCount={}", rank, jokerCount);
                } else if (isValidSequenceWithJoker(playedCards) && isJokerInSequenceAsRank()) {
                    // 階段でジョーカーがこのランクの穴埋めとして機能している可能性
                    // この場合は個別判定が必要（詳細な実装は別途）
                    logger.debug("階段内でのジョーカー代替を検証: rank={}", rank);
                }
            }
        }
        
        // カウント結果をコンテキストに保存（Effectで使用可能）
        String dataKey = getDataKey();
        context.setData(dataKey, count);
        
        if (count > 0) {
            logger.info("条件発火: rank={} count={}", rank, count);
        }
        
        // 1枚以上含まれていればtrue
        return count > 0;
    }
    
    /**
     * 階段にジョーカーが含まれているか判定
     */
    private boolean isValidSequenceWithJoker(List<Card> cards) {
        int n = cards.size();
        if (n < 3) return false;
        
        long jokers = cards.stream()
            .filter(c -> c.getRank() == Card.Rank.JOKER).count();
        return jokers > 0;
    }
    
    /**
     * 階段でジョーカーが指定ランクの代替として機能しているか判定
     * （詳細実装）
     */
    private boolean isJokerInSequenceAsRank() {
        // 階段の場合、ジョーカーの代替ランクを推定する複雑な処理
        // 簡易版: 真と返す（詳細は要実装）
        return true;
    }
    
    @Override
    public String getType() {
        return "CARD_CONTAINS_RANK";
    }
    
    /**
     * チェックするランクを取得
     */
    public int getRank() {
        return rank;
    }
    
    /**
     * このConditionがRuleContextに保存するデータのキーを取得
     * 
     * @return データキー
     */
    public String getDataKey() {
        return "card_count_rank_" + rank;
    }
    
    @Override
    public String toString() {
        return "CardContainsRankCondition{rank=" + rank + "}";
    }
}