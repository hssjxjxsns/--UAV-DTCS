package com.csu.cityuavdtcs.dto;

import lombok.Data;

import java.util.List;

@Data
public class AutoJudgeRuleResultDTO {
    private String key;
    private String message;
    private boolean passed;
    private String severity;
    private List<String> fields;
}

