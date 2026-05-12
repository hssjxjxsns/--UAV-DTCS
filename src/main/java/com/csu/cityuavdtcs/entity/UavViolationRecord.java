package com.csu.cityuavdtcs.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 违规飞行记录表
 * 记录偏离航线、超高度、陌生飞行器等违规行为
 */
public class UavViolationRecord {
    
    private Long id;
    
    // 飞行器ID（可为空，表示陌生飞行器）
    private Long aircraftId;
    
    // 飞行器编号
    private String aircraftNo;
    
    // 飞行器名称
    private String aircraftName;
    
    // 任务ID（可为空，表示未注册飞行器）
    private Long taskId;
    
    // 违规类型：ROUTE_DEVIATION-航线偏离, ALTITUDE_EXCEED-高度超限, 
    // UNREGISTERED-陌生未注册飞行器, AIRSPACE_INTRUSION-空域入侵, 
    // NO_APPROVAL-未审批飞行, OTHER-其他
    private String violationType;
    
    // 违规严重程度：MINOR-轻微, MODERATE-中等, MAJOR-严重, CRITICAL-危急
    private String severity;
    
    // 违规描述
    private String description;
    
    // 违规发生位置-纬度
    private BigDecimal locationLat;
    
    // 违规发生位置-经度
    private BigDecimal locationLng;
    
    // 违规时的高度
    private Integer altitude;
    
    // 预期航线/高度（用于对比）
    private String expectedValue;
    
    // 实际值
    private String actualValue;
    
    // 偏离程度（如距离偏差米数、高度偏差米数）
    private BigDecimal deviationValue;
    
    // 违规发生时间
    private LocalDateTime violationTime;
    
    // 处理状态：PENDING-待处理, HANDLING-处理中, RESOLVED-已解决, IGNORED-已忽略
    private String status;
    
    // 处理人ID
    private Long handlerId;
    
    // 处理时间
    private LocalDateTime handleTime;
    
    // 处理备注
    private String handleRemark;
    
    // 省份
    private String province;
    
    // 真实轨迹坐标点（格式: [lng,lat,alt],[lng,lat,alt],...）
    private String realRoutePoints;
    
    // 是否已处理（0-未处理，1-已处理）
    private Integer isProcessed;
    
    // 是否黑飞（0-否，1-是，黑飞表示无法发送短信处理的违规飞行器）
    private Integer isBlackFly;
    
    // 创建时间
    private LocalDateTime createTime;
    
    // 更新时间
    private LocalDateTime updateTime;

    // Getters and Setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getAircraftId() {
        return aircraftId;
    }

    public void setAircraftId(Long aircraftId) {
        this.aircraftId = aircraftId;
    }

    public String getAircraftNo() {
        return aircraftNo;
    }

    public void setAircraftNo(String aircraftNo) {
        this.aircraftNo = aircraftNo;
    }

    public String getAircraftName() {
        return aircraftName;
    }

    public void setAircraftName(String aircraftName) {
        this.aircraftName = aircraftName;
    }

    public Long getTaskId() {
        return taskId;
    }

    public void setTaskId(Long taskId) {
        this.taskId = taskId;
    }

    public String getViolationType() {
        return violationType;
    }

    public void setViolationType(String violationType) {
        this.violationType = violationType;
    }

    public String getSeverity() {
        return severity;
    }

    public void setSeverity(String severity) {
        this.severity = severity;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public BigDecimal getLocationLat() {
        return locationLat;
    }

    public void setLocationLat(BigDecimal locationLat) {
        this.locationLat = locationLat;
    }

    public BigDecimal getLocationLng() {
        return locationLng;
    }

    public void setLocationLng(BigDecimal locationLng) {
        this.locationLng = locationLng;
    }

    public Integer getAltitude() {
        return altitude;
    }

    public void setAltitude(Integer altitude) {
        this.altitude = altitude;
    }

    public String getExpectedValue() {
        return expectedValue;
    }

    public void setExpectedValue(String expectedValue) {
        this.expectedValue = expectedValue;
    }

    public String getActualValue() {
        return actualValue;
    }

    public void setActualValue(String actualValue) {
        this.actualValue = actualValue;
    }

    public BigDecimal getDeviationValue() {
        return deviationValue;
    }

    public void setDeviationValue(BigDecimal deviationValue) {
        this.deviationValue = deviationValue;
    }

    public LocalDateTime getViolationTime() {
        return violationTime;
    }

    public void setViolationTime(LocalDateTime violationTime) {
        this.violationTime = violationTime;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Long getHandlerId() {
        return handlerId;
    }

    public void setHandlerId(Long handlerId) {
        this.handlerId = handlerId;
    }

    public LocalDateTime getHandleTime() {
        return handleTime;
    }

    public void setHandleTime(LocalDateTime handleTime) {
        this.handleTime = handleTime;
    }

    public String getHandleRemark() {
        return handleRemark;
    }

    public void setHandleRemark(String handleRemark) {
        this.handleRemark = handleRemark;
    }

    public String getProvince() {
        return province;
    }

    public void setProvince(String province) {
        this.province = province;
    }

    public LocalDateTime getCreateTime() {
        return createTime;
    }

    public void setCreateTime(LocalDateTime createTime) {
        this.createTime = createTime;
    }

    public LocalDateTime getUpdateTime() {
        return updateTime;
    }

    public void setUpdateTime(LocalDateTime updateTime) {
        this.updateTime = updateTime;
    }

    public String getRealRoutePoints() {
        return realRoutePoints;
    }

    public void setRealRoutePoints(String realRoutePoints) {
        this.realRoutePoints = realRoutePoints;
    }

    public Integer getIsProcessed() {
        return isProcessed;
    }

    public void setIsProcessed(Integer isProcessed) {
        this.isProcessed = isProcessed;
    }

    public Integer getIsBlackFly() {
        return isBlackFly;
    }

    public void setIsBlackFly(Integer isBlackFly) {
        this.isBlackFly = isBlackFly;
    }
}
