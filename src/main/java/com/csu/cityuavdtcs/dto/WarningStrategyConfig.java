package com.csu.cityuavdtcs.dto;

import lombok.Data;

/**
 * 风险预警自动判定策略配置
 */
@Data
public class WarningStrategyConfig {
    // 禁飞区预警配置
    private double noFlyZoneMargin = 50.0;              // 禁飞区预警边界距离（米）
    private boolean enableNoFlyZoneWarning = true;      // 是否启用禁飞区预警
    
    // 飞行器间距预警配置
    private double proximityThreshold = 100.0;          // 飞行器安全距离阈值（米）
    private double proximityAltitudeDiff = 50.0;         // 飞行器安全高度差（米）
    private double criticalProximityThreshold = 30.0;   // 紧急碰撞距离阈值（米）
    private boolean enableProximityWarning = true;       // 是否启用飞行器间距预警
    
    // 区域拥堵预警配置
    private int trafficDensityThreshold = 10;            // 区域拥堵飞行器数量阈值
    private double trafficGridSize = 0.001;             // 区域检测网格大小（度）
    private boolean enableTrafficDensityWarning = true;  // 是否启用区域拥堵预警
    
    // 高速预警配置
    private double highSpeedThreshold = 30.0;            // 高速阈值（米/秒）
    private boolean enableHighSpeedWarning = true;       // 是否启用高速预警
    
    // 高度异常预警配置
    private double altitudeChangeThreshold = 50.0;       // 高度变化阈值（米/秒）
    private boolean enableAltitudeAbnormalWarning = true; // 是否启用高度异常预警
    
    // 地理围栏偏航配置
    private double geofenceBreachThreshold = 100.0;     // 偏航距离阈值（米）
    private boolean enableGeofenceBreachWarning = true; // 是否启用地理围栏偏航预警
    
    // 预警间隔控制
    private int warningIntervalMinutes = 5;              // 同一预警最小间隔时间（分钟）
}