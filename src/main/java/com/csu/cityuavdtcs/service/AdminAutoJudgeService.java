package com.csu.cityuavdtcs.service;

import com.csu.cityuavdtcs.dto.AircraftApprovalStrategyConfig;
import com.csu.cityuavdtcs.dto.AutoJudgeResultDTO;
import com.csu.cityuavdtcs.dto.TaskApprovalStrategyConfig;

public interface AdminAutoJudgeService {
    TaskApprovalStrategyConfig evaluateTask(Long taskId);
    AircraftApprovalStrategyConfig evaluateAircraft(Long aircraftId);
    AutoJudgeResultDTO judge(String type, Long id);
}
