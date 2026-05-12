package com.csu.cityuavdtcs.dto;

import lombok.Data;

import java.util.List;

@Data
public class AutoJudgeResultDTO {
    private String configType;
    private boolean suggestedApprove;
    private int compliancePercent;
    private List<AutoJudgeRuleResultDTO> rules;
    private List<AutoJudgeDiffItemDTO> diffs;
    private String suggestionReason;
}

