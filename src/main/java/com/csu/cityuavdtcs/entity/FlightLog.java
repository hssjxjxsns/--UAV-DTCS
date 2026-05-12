package com.csu.cityuavdtcs.entity;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class FlightLog {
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
}
