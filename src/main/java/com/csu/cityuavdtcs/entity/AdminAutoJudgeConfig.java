package com.csu.cityuavdtcs.entity;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class AdminAutoJudgeConfig {
    private Long id;
    private String configType;
    private String configJson;
    private Long updateBy;
    private LocalDateTime updateTime;
}
