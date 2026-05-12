package com.csu.cityuavdtcs.entity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class UavTask {
    private Long id;
    private String taskNo;              // 任务编号
    private String taskName;            // 任务名称
    private String taskType;            // 任务类型：PERSONAL-个人 MANNED-载人 AGRICULTURE-农林 TRANSPORT-运输
    private Long creatorId;             // 创建人ID
    private String pilotName;           // 飞手姓名
    private String pilotPhone;          // 飞手电话
    private String pilotIdCard;         // 飞手身份证
    private Long aircraftId;            // 飞行器ID
    private String province;            // 省份
    private Long airspaceId;            // 空域ID
    private Double airspaceLat;         // 空域中心纬度
    private Double airspaceLng;         // 空域中心经度
    private Double airspaceRadius;      // 空域半径(米) - 用于圆形空域
    private String airspaceShape;       // 空域形状：CIRCLE-圆形 POLYGON-多边形 ROUTE-航线
    private String airspacePoints;      // 多边形空域坐标点(JSON数组)
    private String startPoint;          // 起点
    private String endPoint;            // 终点
    private String routeInfo;           // 计划航线信息(JSON) - 用户填写的
    private Integer altitude;           // 飞行高度(m)
    private LocalDateTime startTime;    // 开始时间
    private LocalDateTime endTime;      // 结束时间
    private String description;         // 任务描述

    // 审批相关
    private String approvalStatus;      // PENDING-待审批 APPROVED-已批准 REJECTED-已拒绝
    private Long approverId;            // 审批人ID
    private LocalDateTime approveTime;  // 审批时间
    private String approveRemark;       // 审批备注

    // 任务状态
    private String status;              // PENDING-待执行 EXECUTING-执行中 COMPLETED-已完成 CANCELLED-已取消
    private Integer progress;           // 任务进度(%)

    // 真实航线坐标信息 - 包含高度，用于三维显示
    // 格式: [[lng,lat,alt],[lng,lat,alt],...]
    // 前面是用户填写的route_info，这里real_route_points是Java程序根据真实位置更新的
    private String realRoutePoints;     // 真实航线坐标点(JSON数组，含高度)

    // 新增字段 - 匹配数据库
    private String controlMode;         // 操控模式: REMOTE_CONTROL-遥控 AUTONOMOUS-自主 MIXED-混合 OTHER-其他
    private String flightMode;          // 飞行模式: VLOS-视距内 BVLOS-超视距 OTHER-其他
    private String activityType;        // 飞行活动类型: GENERAL-一般 SPECIAL-特种 TRAINING-训练 OTHER-其他
    private String aerodromeInfo;       // 起降/备降场地
    private String airspaceFlightType;  // 空域飞行类型: RANGE-定点范围 POINT_TO_POINT-点到点
    private String routePlanStrategy;   // 航线规划策略: STRAIGHT-直线 TERRAIN-地形 WEATHER-天气
    private String routePlanMeta;      // 航线规划元信息(JSON)
    private String polygonPoints;      // 多边形顶点坐标(JSON格式)

    // 每周定时计划相关字段
    private Boolean isRecurring;        // 是否为每周定时计划
    private String recurringWeekDays;  // 重复星期，逗号分隔，如 "1,3,5" (0-周日, 1-周一...6-周六)
    private String dailyStartTime;      // 每日开始时间，HH:mm格式
    private String dailyEndTime;        // 每日结束时间，HH:mm格式
    private LocalDateTime recurringStartDate;  // 计划开始日期
    private LocalDateTime recurringEndDate;    // 计划结束日期

    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
