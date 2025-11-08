package com.tus.daihinmin.rules.model;

import com.tus.daihinmin.rules.condition.Condition;
import com.tus.daihinmin.rules.effect.Effect;
import com.tus.daihinmin.rules.timing.RuleTiming;
import java.util.List;
import java.util.ArrayList;

/**
 * 1つのルールを表すクラス
 * 条件、効果、タイミングの3要素で構成される
 */
public class Rule {
    private final String id;
    private final String name;
    private final String description;
    private final RuleTiming timing;
    private final Condition condition;
    private final List<Effect> effects;
    private final int priority;
    private final boolean enabled;
    
    /**
     * コンストラクタ（Builderパターン用）
     */
    private Rule(Builder builder) {
        this.id = builder.id;
        this.name = builder.name;
        this.description = builder.description;
        this.timing = builder.timing;
        this.condition = builder.condition;
        this.effects = builder.effects;
        this.priority = builder.priority;
        this.enabled = builder.enabled;
    }
    
    /**
     * ルールIDを取得
     */
    public String getId() {
        return id;
    }
    
    /**
     * ルール名を取得
     */
    public String getName() {
        return name;
    }
    
    /**
     * ルールの説明を取得
     */
    public String getDescription() {
        return description;
    }
    
    /**
     * 発動タイミングを取得
     */
    public RuleTiming getTiming() {
        return timing;
    }
    
    /**
     * 条件を取得
     */
    public Condition getCondition() {
        return condition;
    }
    
    /**
     * 効果リストを取得
     */
    public List<Effect> getEffects() {
        return new ArrayList<>(effects);
    }
    
    /**
     * 優先度を取得（数値が大きいほど優先）
     */
    public int getPriority() {
        return priority;
    }
    
    /**
     * ルールが有効かどうか
     */
    public boolean isEnabled() {
        return enabled;
    }
    
    @Override
    public String toString() {
        return "Rule{" +
                "id='" + id + '\'' +
                ", name='" + name + '\'' +
                ", timing=" + timing +
                ", condition=" + condition +
                ", effects=" + effects +
                ", priority=" + priority +
                ", enabled=" + enabled +
                '}';
    }
    
    /**
     * Builderクラス
     */
    public static class Builder {
        private String id;
        private String name;
        private String description;
        private RuleTiming timing;
        private Condition condition;
        private List<Effect> effects = new ArrayList<>();
        private int priority = 0;
        private boolean enabled = true;
        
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
        
        public Builder timing(RuleTiming timing) {
            this.timing = timing;
            return this;
        }
        
        public Builder condition(Condition condition) {
            this.condition = condition;
            return this;
        }
        
        public Builder addEffect(Effect effect) {
            this.effects.add(effect);
            return this;
        }
        
        public Builder effects(List<Effect> effects) {
            this.effects = new ArrayList<>(effects);
            return this;
        }
        
        public Builder priority(int priority) {
            this.priority = priority;
            return this;
        }
        
        public Builder enabled(boolean enabled) {
            this.enabled = enabled;
            return this;
        }
        
        public Rule build() {
            if (id == null || id.isEmpty()) {
                throw new IllegalStateException("Rule ID is required");
            }
            if (name == null || name.isEmpty()) {
                throw new IllegalStateException("Rule name is required");
            }
            if (timing == null) {
                throw new IllegalStateException("Rule timing is required");
            }
            if (condition == null) {
                throw new IllegalStateException("Rule condition is required");
            }
            if (effects == null || effects.isEmpty()) {
                throw new IllegalStateException("At least one effect is required");
            }
            
            return new Rule(this);
        }
    }
}