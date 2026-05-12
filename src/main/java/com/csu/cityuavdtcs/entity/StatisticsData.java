package com.csu.cityuavdtcs.entity;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class StatisticsData {
    private Long id;
    private LocalDate statDate;
    private Long userId;
    private Long enterpriseId;
    private Integer taskCount;
    private Integer completedTaskCount;
    private Integer flightCount;
    private Integer totalFlightTime;
    private BigDecimal totalFlightDistance;
    private BigDecimal airspaceUsageRate;
    private Integer aircraftUsageCount;
    private LocalDateTime createTime;
}
