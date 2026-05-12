package com.csu.cityuavdtcs.entity;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class LandingPoint {
    private Long id;
    private String pointName;
    private String pointType;
    private BigDecimal latitude;
    private BigDecimal longitude;
    private Integer altitude;
    private String address;
    private String province;
    private Integer capacity;
    private Long operatorId;
    private Integer status;
    // 申请相关字段
    private String sourceType; // 来源类型: USER-用户申请 ADMIN-管理员添加
    private String approvalStatus; // 审批状态: PENDING-待审批 APPROVED-已批准 REJECTED-已拒绝
    private Long approverId; // 审批人ID
    private LocalDateTime approveTime; // 审批时间
    private String approveRemark; // 审批备注
}
