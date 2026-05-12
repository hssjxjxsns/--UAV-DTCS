package com.csu.cityuavdtcs.dto;

import lombok.Data;

@Data
public class AutoJudgeDiffItemDTO {
    private String field;
    private Object beforeValue;
    private Object afterValue;
    private boolean changed;
    private boolean ignored;
}

