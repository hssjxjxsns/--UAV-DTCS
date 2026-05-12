package com.csu.cityuavdtcs.service;

import com.csu.cityuavdtcs.dto.AircraftApprovalStrategyConfig;
import com.csu.cityuavdtcs.dto.TaskApprovalStrategyConfig;
import com.csu.cityuavdtcs.dto.WarningStrategyConfig;

public interface AdminAutoJudgeConfigService {
    TaskApprovalStrategyConfig getTaskConfig();
    AircraftApprovalStrategyConfig getAircraftConfig();
    WarningStrategyConfig getWarningConfig();
    void saveTaskConfig(TaskApprovalStrategyConfig config, Long updateBy);
    void saveAircraftConfig(AircraftApprovalStrategyConfig config, Long updateBy);
    void saveWarningConfig(WarningStrategyConfig config, Long updateBy);
}
