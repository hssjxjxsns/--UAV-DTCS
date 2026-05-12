package com.csu.cityuavdtcs.entity;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 自动预警记录表
 */
@Data
public class UavAutoWarning {
    private Long id;
    
    // 飞行器基本信息
    private Long aircraftId;        // 飞行器ID（可为空，表示陌生飞行器）
    private String aircraftNo;      // 飞行器编号
    private String aircraftName;    // 飞行器名称
    
    // 预警信息
    private String warningType;     // 预警类型
    private String warningLevel;    // 预警等级
    private String warningTitle;    // 预警标题
    private String warningContent;  // 预警详细内容
    
    // 位置信息
    private BigDecimal locationLat; // 纬度
    private BigDecimal locationLng; // 经度
    private Integer altitude;       // 高度
    
    // 关联信息
    private Long relatedId;         // 关联ID
    private String relatedInfo;     // 关联信息JSON
    
    // 处理状态
    private String status;          // 状态
    private Long handlerId;         // 处理人ID
    private LocalDateTime handleTime;   // 处理时间
    private String handleRemark;    // 处理备注
    
    private String province;        // 省份
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    
    // 预警类型常量
    public static final String TYPE_NO_FLY_ZONE = "NO_FLY_ZONE";       // 进入禁飞区
    public static final String TYPE_UNREGISTERED = "UNREGISTERED";     // 未知飞行器
    public static final String TYPE_UNAUTHORIZED = "UNAUTHORIZED";     // 违法起飞
    public static final String TYPE_WEATHER = "WEATHER";               // 恶劣天气
    public static final String TYPE_TRAFFIC_DENSITY = "TRAFFIC_DENSITY"; // 飞行器过多
    public static final String TYPE_PROXIMITY = "PROXIMITY";           // 飞行器距离过近
    public static final String TYPE_HIGH_SPEED = "HIGH_SPEED";         // 高速预警
    public static final String TYPE_ALTITUDE_ABNORMAL = "ALTITUDE_ABNORMAL"; // 高度异常
    public static final String TYPE_GEOFENCE_BREACH = "GEOFENCE_BREACH"; // 地理围栏偏航
    
    // 预警等级常量
    public static final String LEVEL_LOW = "LOW";
    public static final String LEVEL_MEDIUM = "MEDIUM";
    public static final String LEVEL_HIGH = "HIGH";
    public static final String LEVEL_CRITICAL = "CRITICAL";
    
    // 状态常量
    public static final String STATUS_ACTIVE = "ACTIVE";
    public static final String STATUS_HANDLING = "HANDLING";
    public static final String STATUS_RESOLVED = "RESOLVED";
    public static final String STATUS_IGNORED = "IGNORED";
}
