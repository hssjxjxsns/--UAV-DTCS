package com.csu.cityuavdtcs.entity;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class AirspaceApplication {
    private Long id;
    private String applicationNo;
    private Long applicantId;
    private Long airspaceId;
    private Long routeId;
    private String altitudeLayer;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private String purpose;
    private String routePoints;
    private String province;
    private String status; // PENDING-待审批 APPROVED-已批准 REJECTED-已拒绝 EXPIRED-已过期
    private Long approverId;
    private LocalDateTime approveTime;
    private String approveRemark;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
