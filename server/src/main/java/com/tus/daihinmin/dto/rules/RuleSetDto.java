package com.tus.daihinmin.dto.rules;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.ArrayList;
import java.util.List;

/**
 * ルールセットのDTO（Data Transfer Object）
 * クライアントから送信されるJSONをこのオブジェクトにマッピングする
 */
public class RuleSetDto {
    
    @JsonProperty("id")
    @NotBlank(message = "RuleSet ID is required")
    private String id;
    
    @JsonProperty("name")
    @NotBlank(message = "RuleSet name is required")
    private String name;
    
    @JsonProperty("description")
    private String description;
    
    @JsonProperty("jokerCount")
    private Integer jokerCount;
    
    @JsonProperty("rules")
    @NotNull(message = "Rules list cannot be null")
    @Valid
    private List<RuleDto> rules = new ArrayList<>();
    
    // デフォルトコンストラクタ（Jacksonに必要）
    public RuleSetDto() {
    }
    
    public RuleSetDto(String id, String name, String description, List<RuleDto> rules) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.rules = rules;
    }

    public Integer getJokerCount() {
        return jokerCount;
    }

    public void setJokerCount(Integer jokerCount) {
        this.jokerCount = jokerCount;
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
    
    public List<RuleDto> getRules() {
        return rules;
    }
    
    public void setRules(List<RuleDto> rules) {
        this.rules = rules;
    }
    
    @Override
    public String toString() {
        return "RuleSetDto{" +
                "id='" + id + '\'' +
                ", name='" + name + '\'' +
                ", description='" + description + '\'' +
                ", rules=" + rules.size() + " rules" +
                '}';
    }
}