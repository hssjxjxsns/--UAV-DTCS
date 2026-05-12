package com.csu.cityuavdtcs.entity;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class UavAircraft {
    private Long id;
    private String aircraftNo;          // 飞行器编号
    private String aircraftName;        // 飞行器名称
    private String aircraftType;        // 飞行器类型：多旋翼/固定翼/直升机等
    private String manufacturer;        // 制造商
    private String province;            // 所属省份
    private BigDecimal maxLoad;         // 最大载重(kg)
    private Integer maxAltitude;        // 最大飞行高度(m)
    private Integer maxSpeed;           // 最大速度(km/h)
    private Integer maxRange;           // 最大航程(km)
    private Integer batteryLife;        // 续航时间(分钟)
    private String imageUrl;            // 飞行器图片
    private Long ownerId;               // 所属用户ID
    private String pilotName;           // 飞手姓名
    private String pilotPhone;          // 飞手电话
    private String pilotIdCard;         // 飞手身份证
    private Long pilotId;               // 飞手ID
    private Integer userType;           // 用户类型：1-个人 2-企业
    private Integer status;             // 状态：0-故障 1-正常 2-飞行中 3-维修中
    private String approvalStatus;      // 审批状态：PENDING-待审批 APPROVED-已批准 REJECTED-已拒绝
    private Long approverId;            // 审批人ID
    private LocalDateTime approveTime;  // 审批时间
    private String approveRemark;       // 审批备注
    private LocalDateTime noFlyUntil;   // 禁飞截止时间
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
