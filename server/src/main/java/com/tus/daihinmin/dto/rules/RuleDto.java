package com.tus.daihinmin.dto.rules;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * ルールのDTO（Data Transfer Object）
 * クライアントから送信される個別ルールのJSONをこのオブジェクトにマッピングする
 */
public class RuleDto {
    
    @JsonProperty("id")
    @NotBlank(message = "Rule ID is required")
    private String id;
    
    @JsonProperty("name")
    @NotBlank(message = "Rule name is required")
    private String name;
    
    @JsonProperty("description")
    private String description;
    
    @JsonProperty("timing")
    @NotBlank(message = "Rule timing is required")
    private String timing;
    
    @JsonProperty("condition")
    @NotNull(message = "Condition is required")
    private Map<String, Object> condition;
    
    @JsonProperty("effects")
    @NotNull(message = "Effects list cannot be null")
    private List<Map<String, Object>> effects = new ArrayList<>();
    
    @JsonProperty("priority")
    private Integer priority = 0;
    
    @JsonProperty("enabled")
    private Boolean enabled = true;
    
    // デフォルトコンストラクタ（Jacksonに必要）
    public RuleDto() {
    }
    
    public RuleDto(String id, String name, String description, String timing,
                   Map<String, Object> condition, List<Map<String, Object>> effects,
                   Integer priority, Boolean enabled) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.timing = timing;
        this.condition = condition;
        this.effects = effects;
        this.priority = priority;
        this.enabled = enabled;
    }
    
    // Getters and Setters
    public String getId() {
        return id;
    }
    
    public void setId(String id) {
        this.id = id;
    }
    
    public String getName() {
        return name;
    }
    
    public void setName(String name) {
        this.name = name;
    }
    
    public String getDescription() {
        return description;
    }
    
    public void setDescription(String description) {
        this.description = description;
    }
    
    public String getTiming() {
        return timing;
    }
    
    public void setTiming(String timing) {
        this.timing = timing;
    }
    
    public Map<String, Object> getCondition() {
        return condition;
    }
    
    public void setCondition(Map<String, Object> condition) {
        this.condition = condition;
    }
    
    public List<Map<String, Object>> getEffects() {
        return effects;
    }
    
    public void setEffects(List<Map<String, Object>> effects) {
        this.effects = effects;
    }
    
    public Integer getPriority() {
        return priority != null ? priority : 0;
    }
    
    public void setPriority(Integer priority) {
        this.priority = priority;
    }
    
    public Boolean getEnabled() {
        return enabled != null ? enabled : true;
    }
    
    public void setEnabled(Boolean enabled) {
        this.enabled = enabled;
    }
    
    @Override
    public String toString() {
        return "RuleDto{" +
                "id='" + id + '\'' +
                ", name='" + name + '\'' +
                ", timing='" + timing + '\'' +
                ", priority=" + priority +
                ", enabled=" + enabled +
                '}';
    }
}