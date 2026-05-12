package com.csu.cityuavdtcs.dto;

import lombok.Data;
import java.util.List;
import java.util.Map;

@Data
public class TaskApprovalStrategyConfig {
    private double passThreshold;
    private int maxConcurrentAirspaceTasks;
    private double concurrencyCheckRadius; // km
    private double minSeparationDistance; // m
    private boolean forceAirspaceIdSelection;
    private int maxFlightAltitude;
    private Map<String, Integer> typeAltitudeLimits; // taskType -> altitude

    // 新增规则配置
    private int maxFlightDuration; // 最大飞行时长（分钟）
    private int minAdvanceBookingTime; // 最小提前申报时间（小时）
    private boolean restrictNightFlight; // 是否限制夜间飞行
    private int nightFlightStartHour; // 夜间飞行开始时间
    private int nightFlightEndHour; // 夜间飞行结束时间
    private boolean checkNoFlyZones; // 是否检查禁飞区
    private double minLandingPointDistance; // 起降点最小距离（km）
    private boolean requirePilotLicense; // 是否要求飞行员执照

    // 空域规则配置
    private boolean checkAirspaceRules; // 是否检查空域规则
    private boolean allowControlledZone; // 是否允许进入管制区
    private boolean allowRestrictedZone; // 是否允许进入限制区
    private boolean allowProhibitedZone; // 是否允许进入禁飞区（通常不允许）
}
