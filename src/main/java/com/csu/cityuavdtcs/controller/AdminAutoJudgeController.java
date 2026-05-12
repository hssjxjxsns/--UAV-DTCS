package com.csu.cityuavdtcs.controller;

import com.csu.cityuavdtcs.common.Result;
import com.csu.cityuavdtcs.dto.*;
import com.csu.cityuavdtcs.service.AdminAutoJudgeConfigService;
import com.csu.cityuavdtcs.service.AdminAutoJudgeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/auto-judge")
public class AdminAutoJudgeController {

    @Autowired
    private AdminAutoJudgeConfigService configService;

    @Autowired
    private AdminAutoJudgeService autoJudgeService;

    @GetMapping("/config/task")
    public Result<TaskApprovalStrategyConfig> getTaskConfig() {
        TaskApprovalStrategyConfig config = configService.getTaskConfig();
        return Result.success(config);
    }

    @PutMapping("/config/task")
    public Result<Void> saveTaskConfig(@RequestBody TaskApprovalStrategyConfig config, @RequestParam Long updateBy) {
        configService.saveTaskConfig(config, updateBy);
        return Result.success();
    }

    @GetMapping("/config/aircraft")
    public Result<AircraftApprovalStrategyConfig> getAircraftConfig() {
        AircraftApprovalStrategyConfig config = configService.getAircraftConfig();
        return Result.success(config);
    }

    @PutMapping("/config/aircraft")
    public Result<Void> saveAircraftConfig(@RequestBody AircraftApprovalStrategyConfig config, @RequestParam Long updateBy) {
        configService.saveAircraftConfig(config, updateBy);
        return Result.success();
    }

    @GetMapping("/config/warning")
    public Result<WarningStrategyConfig> getWarningConfig() {
        WarningStrategyConfig config = configService.getWarningConfig();
        return Result.success(config);
    }

    @PutMapping("/config/warning")
    public Result<Void> saveWarningConfig(@RequestBody WarningStrategyConfig config, @RequestParam Long updateBy) {
        configService.saveWarningConfig(config, updateBy);
        return Result.success();
    }

    @PostMapping("/evaluate/task/{id}")
    public Result<TaskApprovalStrategyConfig> evaluateTask(@PathVariable Long id) {
        TaskApprovalStrategyConfig config = autoJudgeService.evaluateTask(id);
        return Result.success(config);
    }

    @PostMapping("/evaluate/aircraft/{id}")
    public Result<AircraftApprovalStrategyConfig> evaluateAircraft(@PathVariable Long id) {
        AircraftApprovalStrategyConfig config = autoJudgeService.evaluateAircraft(id);
        return Result.success(config);
    }

    @PostMapping("/judge/{type}/{id}")
    public Result<AutoJudgeResultDTO> judge(@PathVariable String type, @PathVariable Long id) {
        AutoJudgeResultDTO result = autoJudgeService.judge(type.toUpperCase(), id);
        return Result.success(result);
    }
}
