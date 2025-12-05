package com.tus.daihinmin.rules.model;

import com.tus.daihinmin.rules.timing.RuleTiming;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.stream.Collectors;

/**
 * ルールセット全体を管理するクラス
 * 複数のルールをまとめて管理し、タイミングごとに適切なルールを取得する
 */
public class RuleSet {
    private final String id;
    private final String name;
    private final String description;
    private final int jokerCount;
    private final List<Rule> rules;
    private final Map<RuleTiming, List<Rule>> rulesByTiming;
    
    /**
     * コンストラクタ
     * 
     * @param id ルールセットID
     * @param name ルールセット名
     * @param description 説明
     * @param rules ルールのリスト
     */
    public RuleSet(String id, String name, String description, List<Rule> rules) {
        this(id, name, description, rules, 0);
    }

    /**
     * 新しいコンストラクタ: ジョーカー枚数を含める
     */
    public RuleSet(String id, String name, String description, List<Rule> rules, int jokerCount) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.jokerCount = jokerCount;
        this.rules = new ArrayList<>(rules);
        this.rulesByTiming = indexRulesByTiming(this.rules);
    }
    
    /**
     * デフォルトコンストラクタ（空のルールセット）
     */
    public RuleSet() {
        this("default", "Default Rule Set", "Empty rule set", new ArrayList<>());
    }
    
    /**
     * タイミングごとにルールをインデックス化
     */
    private Map<RuleTiming, List<Rule>> indexRulesByTiming(List<Rule> rules) {
        Map<RuleTiming, List<Rule>> index = new HashMap<>();
        
        for (Rule rule : rules) {
            if (!rule.isEnabled()) {
                continue;
            }
            
            RuleTiming timing = rule.getTiming();
            index.computeIfAbsent(timing, k -> new ArrayList<>()).add(rule);
        }
        
        // 各タイミングのルールリストを優先度順にソート
        for (List<Rule> ruleList : index.values()) {
            ruleList.sort(Comparator.comparingInt(Rule::getPriority).reversed());
        }
        
        return index;
    }
    
    /**
     * ルールセットIDを取得
     */
    public String getId() {
        return id;
    }
    
    /**
     * ルールセット名を取得
     */
    public String getName() {
        return name;
    }
    
    /**
     * 説明を取得
     */
    public String getDescription() {
        return description;
    }

    /**
     * ルールセットに含めるジョーカー枚数を取得
     */
    public int getJokerCount() {
        return jokerCount;
    }
    
    /**
     * 全てのルールを取得
     */
    public List<Rule> getAllRules() {
        return Collections.unmodifiableList(rules);
    }
    
    /**
     * 有効なルールのみを取得
     */
    public List<Rule> getEnabledRules() {
        return rules.stream()
                .filter(Rule::isEnabled)
                .collect(Collectors.toList());
    }
    
    /**
     * 指定されたタイミングのルールを取得（優先度順）
     * 
     * @param timing ルールタイミング
     * @return 該当するルールのリスト（優先度が高い順）
     */
    public List<Rule> getRulesByTiming(RuleTiming timing) {
        List<Rule> rules = rulesByTiming.get(timing);
        return rules != null ? Collections.unmodifiableList(rules) : Collections.emptyList();
    }
    
    /**
     * IDでルールを取得
     * 
     * @param ruleId ルールID
     * @return 該当するルール（存在しない場合はnull）
     */
    public Rule getRuleById(String ruleId) {
        return rules.stream()
                .filter(rule -> rule.getId().equals(ruleId))
                .findFirst()
                .orElse(null);
    }
    
    /**
     * ルールの数を取得
     */
    public int getRuleCount() {
        return rules.size();
    }
    
    /**
     * 有効なルールの数を取得
     */
    public int getEnabledRuleCount() {
        return (int) rules.stream().filter(Rule::isEnabled).count();
    }
    
    /**
     * ルールが存在するか確認
     * 
     * @param ruleId ルールID
     * @return 存在する場合true
     */
    public boolean hasRule(String ruleId) {
        return getRuleById(ruleId) != null;
    }
    
    /**
     * ルールセットのコピーを作成（新しいルールを追加したバージョン）
     * 
     * @param newRule 追加するルール
     * @return 新しいルールセット
     */
    public RuleSet withRule(Rule newRule) {
        List<Rule> newRules = new ArrayList<>(this.rules);
        newRules.add(newRule);
        return new RuleSet(this.id, this.name, this.description, newRules);
    }
    
    /**
     * ルールセットのコピーを作成（指定されたルールを除外したバージョン）
     * 
     * @param ruleId 除外するルールのID
     * @return 新しいルールセット
     */
    public RuleSet withoutRule(String ruleId) {
        List<Rule> newRules = rules.stream()
                .filter(rule -> !rule.getId().equals(ruleId))
                .collect(Collectors.toList());
        return new RuleSet(this.id, this.name, this.description, newRules);
    }
    
    @Override
    public String toString() {
        return "RuleSet{" +
                "id='" + id + '\'' +
                ", name='" + name + '\'' +
                ", ruleCount=" + getRuleCount() +
                ", enabledRuleCount=" + getEnabledRuleCount() +
                '}';
    }
    
    /**
     * Builderクラス
     */
    public static class Builder {
        private String id;
        private String name;
        private String description;
        private List<Rule> rules = new ArrayList<>();
        private int jokerCount = 0;
        
        public Builder id(String id) {
            this.id = id;
            return this;
        }
        
        public Builder name(String name) {
            this.name = name;
            return this;
        }
        
        public Builder description(String description) {
            this.description = description;
            return this;
        }
        
        public Builder addRule(Rule rule) {
            this.rules.add(rule);
            return this;
        }
        
        public Builder rules(List<Rule> rules) {
            this.rules = new ArrayList<>(rules);
            return this;
        }

        public Builder jokerCount(int jokerCount) {
            this.jokerCount = jokerCount;
            return this;
        }
        
        public RuleSet build() {
            if (id == null || id.isEmpty()) {
                throw new IllegalStateException("RuleSet ID is required");
            }
            if (name == null || name.isEmpty()) {
                throw new IllegalStateException("RuleSet name is required");
            }
            
            return new RuleSet(id, name, description, rules, jokerCount);
        }
    }
}