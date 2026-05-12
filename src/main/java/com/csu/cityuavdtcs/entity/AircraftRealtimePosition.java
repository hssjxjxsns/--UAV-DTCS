package com.csu.cityuavdtcs.entity;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 飞行器实时位置模拟表
 * 用于存储模拟的实时飞行数据
 */
@Data
public class AircraftRealtimePosition {
    private Long id;
    
    // 飞行器基本信息
    private Long aircraftId;
    private String aircraftNo;
    private String aircraftName;
    private String aircraftType;
    private Long ownerId;
    private String pilotName;
    private String pilotPhone;
    
    // 实时位置信息
    private BigDecimal locationLat;      // 纬度
    private BigDecimal locationLng;      // 经度
    private Integer locationAltitude;    // 高度(m)
    private Double currentSpeed;         // 当前速度(m/s)
    private Integer currentBattery;      // 当前电量(%)
    private String flightStatus;         // FLYING-飞行中 STANDBY-待机
    
    // 记录时间
    private LocalDateTime recordTime;    // 记录创建时间
    
    private LocalDateTime createTime;
}
