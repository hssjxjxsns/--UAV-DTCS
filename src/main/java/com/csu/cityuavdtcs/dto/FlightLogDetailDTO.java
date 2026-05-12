package com.csu.cityuavdtcs.dto;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 飞行日志详细信息DTO（包含关联的任务和空域信息）
 */
@Data
public class FlightLogDetailDTO {
    // 飞行日志基本信息
    private Long id;
    private Long taskId;
    private Long aircraftId;
    private Long pilotId;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private Integer flightDuration;
    private BigDecimal flightDistance;
    private Integer maxAltitude;
    private BigDecimal avgSpeed;
    private String trajectory;
    private BigDecimal batteryUsage;
    private String status;
    private String remarks;
    private LocalDateTime createTime;
    
    // 关联的任务信息
    private String taskNo;
    private String taskName;
    private String taskType;
    
    // 关联的飞行器信息
    private String aircraftName;
    private String aircraftModel;
    
    // 关联的飞手信息
    private String pilotName;
    private String pilotPhone;
    
    // 关联的空域信息
    private String airspaceShape;
    private Double airspaceLng;
    private Double airspaceLat;
    private Integer airspaceRadius;
    private String airspacePoints;
}
