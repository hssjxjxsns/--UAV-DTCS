package com.csu.cityuavdtcs.service.impl;

import com.csu.cityuavdtcs.dto.AircraftApprovalStrategyConfig;
import com.csu.cityuavdtcs.dto.TaskApprovalStrategyConfig;
import com.csu.cityuavdtcs.dto.WarningStrategyConfig;
import com.csu.cityuavdtcs.entity.AdminAutoJudgeConfig;
import com.csu.cityuavdtcs.mapper.AdminAutoJudgeConfigMapper;
import com.csu.cityuavdtcs.service.AdminAutoJudgeConfigService;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

@Service
public class AdminAutoJudgeConfigServiceImpl implements AdminAutoJudgeConfigService {

    @Autowired
    private AdminAutoJudgeConfigMapper configMapper;

    @Autowired
    private ObjectMapper objectMapper;

    private static final String DEFAULT_IGNORE_FIELDS = "[]";
    private static final double DEFAULT_PASS_THRESHOLD = 70.0;
    private static final int DEFAULT_MAX_CONCURRENT_AIRSPACE_TASKS = 5;
    private static final double DEFAULT_CONCURRENT_CHECK_RADIUS = 5.0; // 5km
    private static final double DEFAULT_MIN_SEPARATION_DISTANCE = 50.0; // 50m
    private static final boolean DEFAULT_FORCE_AIRSPACE_ID_SELECTION = false;
    private static final int DEFAULT_MAX_FLIGHT_ALTITUDE = 120;
    private static final boolean DEFAULT_REQUIRE_IMAGE_UPLOAD = false;
    private static final double DEFAULT_MIN_MAX_PAYLOAD = 0.5;
    
    // 风险预警配置默认值
    private static final double DEFAULT_NO_FLY_ZONE_MARGIN = 50.0;          // 禁飞区预警边界距离（米）
    private static final double DEFAULT_PROXIMITY_THRESHOLD = 100.0;       // 飞行器安全距离阈值（米）
    private static final double DEFAULT_PROXIMITY_ALTITUDE_DIFF = 50.0;    // 飞行器安全高度差（米）
    private static final double DEFAULT_CRITICAL_PROXIMITY_THRESHOLD = 30.0; // 紧急碰撞距离阈值（米）
    private static final int DEFAULT_TRAFFIC_DENSITY_THRESHOLD = 10;      // 区域拥堵飞行器数量阈值
    private static final double DEFAULT_TRAFFIC_GRID_SIZE = 0.001;         // 区域检测网格大小（度）
    private static final int DEFAULT_WARNING_INTERVAL_MINUTES = 5;         // 同一预警最小间隔时间（分钟）

    @Override
    public TaskApprovalStrategyConfig getTaskConfig() {
        AdminAutoJudgeConfig config = configMapper.selectByConfigType("TASK");
        if (config == null) {
            return getDefaultTaskConfig();
        }
        try {
            return objectMapper.readValue(config.getConfigJson(), TaskApprovalStrategyConfig.class);
        } catch (Exception e) {
            return getDefaultTaskConfig();
        }
    }

    @Override
    public AircraftApprovalStrategyConfig getAircraftConfig() {
        AdminAutoJudgeConfig config = configMapper.selectByConfigType("AIRCRAFT");
        if (config == null) {
            return getDefaultAircraftConfig();
        }
        try {
            return objectMapper.readValue(config.getConfigJson(), AircraftApprovalStrategyConfig.class);
        } catch (Exception e) {
            return getDefaultAircraftConfig();
        }
    }

    @Override
    public WarningStrategyConfig getWarningConfig() {
        AdminAutoJudgeConfig config = configMapper.selectByConfigType("WARNING");
        if (config == null) {
            return getDefaultWarningConfig();
        }
        try {
            return objectMapper.readValue(config.getConfigJson(), WarningStrategyConfig.class);
        } catch (Exception e) {
            return getDefaultWarningConfig();
        }
    }

    @Override
    @Transactional
    public void saveTaskConfig(TaskApprovalStrategyConfig config, Long updateBy) {
        AdminAutoJudgeConfig dbConfig = configMapper.selectByConfigType("TASK");
        try {
            String configJson = objectMapper.writeValueAsString(config);
            if (dbConfig == null) {
                dbConfig = new AdminAutoJudgeConfig();
                dbConfig.setConfigType("TASK");
                dbConfig.setConfigJson(configJson);
                dbConfig.setUpdateBy(updateBy);
                dbConfig.setUpdateTime(LocalDateTime.now());
                configMapper.insert(dbConfig);
            } else {
                dbConfig.setConfigJson(configJson);
                dbConfig.setUpdateBy(updateBy);
                dbConfig.setUpdateTime(LocalDateTime.now());
                configMapper.updateByConfigType(dbConfig);
            }
        } catch (Exception e) {
            throw new RuntimeException("保存任务审批策略配置失败", e);
        }
    }

    @Override
    @Transactional
    public void saveAircraftConfig(AircraftApprovalStrategyConfig config, Long updateBy) {
        AdminAutoJudgeConfig dbConfig = configMapper.selectByConfigType("AIRCRAFT");
        try {
            String configJson = objectMapper.writeValueAsString(config);
            if (dbConfig == null) {
                dbConfig = new AdminAutoJudgeConfig();
                dbConfig.setConfigType("AIRCRAFT");
                dbConfig.setConfigJson(configJson);
                dbConfig.setUpdateBy(updateBy);
                dbConfig.setUpdateTime(LocalDateTime.now());
                configMapper.insert(dbConfig);
            } else {
                dbConfig.setConfigJson(configJson);
                dbConfig.setUpdateBy(updateBy);
                dbConfig.setUpdateTime(LocalDateTime.now());
                configMapper.updateByConfigType(dbConfig);
            }
        } catch (Exception e) {
            throw new RuntimeException("保存飞行器审批策略配置失败", e);
        }
    }

    private TaskApprovalStrategyConfig getDefaultTaskConfig() {
        TaskApprovalStrategyConfig config = new TaskApprovalStrategyConfig();
        config.setPassThreshold(DEFAULT_PASS_THRESHOLD);
        config.setMaxConcurrentAirspaceTasks(DEFAULT_MAX_CONCURRENT_AIRSPACE_TASKS);
        config.setConcurrencyCheckRadius(DEFAULT_CONCURRENT_CHECK_RADIUS);
        config.setMinSeparationDistance(DEFAULT_MIN_SEPARATION_DISTANCE);
        config.setForceAirspaceIdSelection(DEFAULT_FORCE_AIRSPACE_ID_SELECTION);
        config.setMaxFlightAltitude(DEFAULT_MAX_FLIGHT_ALTITUDE);
        config.setTypeAltitudeLimits(Collections.emptyMap());
        // 新增字段默认值
        config.setMaxFlightDuration(120);  // 最大飞行时长120分钟
        config.setMinAdvanceBookingTime(24);  // 最小提前申报24小时
        config.setRestrictNightFlight(false);  // 不限制夜间飞行
        config.setNightFlightStartHour(22);  // 夜间开始22点
        config.setNightFlightEndHour(6);  // 夜间结束6点
        config.setCheckNoFlyZones(true);  // 检查禁飞区
        config.setMinLandingPointDistance(0.5);  // 起降点最小距离0.5km
        config.setRequirePilotLicense(false);  // 不要求飞行员执照
        config.setCheckAirspaceRules(true);  // 检查空域规则
        config.setAllowControlledZone(true);  // 允许管制区
        config.setAllowRestrictedZone(false);  // 不允许限制区
        config.setAllowProhibitedZone(false);  // 不允许禁飞区
        return config;
    }

    private AircraftApprovalStrategyConfig getDefaultAircraftConfig() {
        AircraftApprovalStrategyConfig config = new AircraftApprovalStrategyConfig();
        config.setPassThreshold(DEFAULT_PASS_THRESHOLD);
        config.setRequireImageUpload(DEFAULT_REQUIRE_IMAGE_UPLOAD);
        config.setMaxFlightAltitude(DEFAULT_MAX_FLIGHT_ALTITUDE);
        config.setMinMaxPayload(DEFAULT_MIN_MAX_PAYLOAD);
        config.setTypeMaxLoadLimits(Collections.emptyMap());
        config.setCheckBatteryLife(false);
        return config;
    }

    @Override
    @Transactional
    public void saveWarningConfig(WarningStrategyConfig config, Long updateBy) {
        AdminAutoJudgeConfig dbConfig = configMapper.selectByConfigType("WARNING");
        try {
            String configJson = objectMapper.writeValueAsString(config);
            if (dbConfig == null) {
                dbConfig = new AdminAutoJudgeConfig();
                dbConfig.setConfigType("WARNING");
                dbConfig.setConfigJson(configJson);
                dbConfig.setUpdateBy(updateBy);
                dbConfig.setUpdateTime(LocalDateTime.now());
                configMapper.insert(dbConfig);
            } else {
                dbConfig.setConfigJson(configJson);
                dbConfig.setUpdateBy(updateBy);
                dbConfig.setUpdateTime(LocalDateTime.now());
                configMapper.updateByConfigType(dbConfig);
            }
        } catch (Exception e) {
            throw new RuntimeException("保存风险预警策略配置失败", e);
        }
    }

    private WarningStrategyConfig getDefaultWarningConfig() {
        WarningStrategyConfig config = new WarningStrategyConfig();
        config.setNoFlyZoneMargin(DEFAULT_NO_FLY_ZONE_MARGIN);
        config.setEnableNoFlyZoneWarning(true);
        config.setProximityThreshold(DEFAULT_PROXIMITY_THRESHOLD);
        config.setProximityAltitudeDiff(DEFAULT_PROXIMITY_ALTITUDE_DIFF);
        config.setCriticalProximityThreshold(DEFAULT_CRITICAL_PROXIMITY_THRESHOLD);
        config.setEnableProximityWarning(true);
        config.setTrafficDensityThreshold(DEFAULT_TRAFFIC_DENSITY_THRESHOLD);
        config.setTrafficGridSize(DEFAULT_TRAFFIC_GRID_SIZE);
        config.setEnableTrafficDensityWarning(true);
        config.setWarningIntervalMinutes(DEFAULT_WARNING_INTERVAL_MINUTES);
        return config;
    }
}
