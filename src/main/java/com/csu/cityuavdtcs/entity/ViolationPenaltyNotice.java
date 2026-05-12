package com.csu.cityuavdtcs.entity;

import java.time.LocalDateTime;

/**
 * 违规处罚公告表
 */
public class ViolationPenaltyNotice {

    private Long id;
    private Long violationRecordId;
    private Long aircraftId;
    private String penaltyType;
    private String penaltyTitle;
    private String penaltyContent;
    private String penaltyStatus;
    private Integer durationHours;
    private LocalDateTime decisionTime;
    private LocalDateTime publishTime;
    private Long operatorId;
    private Long notificationId;
    private Integer appealCount;
    private String appealReason;
    private LocalDateTime appealTime;
    private Long ownerId;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getViolationRecordId() {
        return violationRecordId;
    }

    public void setViolationRecordId(Long violationRecordId) {
        this.violationRecordId = violationRecordId;
    }

    public Long getAircraftId() {
        return aircraftId;
    }

    public void setAircraftId(Long aircraftId) {
        this.aircraftId = aircraftId;
    }

    public String getPenaltyType() {
        return penaltyType;
    }

    public void setPenaltyType(String penaltyType) {
        this.penaltyType = penaltyType;
    }

    public String getPenaltyTitle() {
        return penaltyTitle;
    }

    public void setPenaltyTitle(String penaltyTitle) {
        this.penaltyTitle = penaltyTitle;
    }

    public String getPenaltyContent() {
        return penaltyContent;
    }

    public void setPenaltyContent(String penaltyContent) {
        this.penaltyContent = penaltyContent;
    }

    public String getPenaltyStatus() {
        return penaltyStatus;
    }

    public void setPenaltyStatus(String penaltyStatus) {
        this.penaltyStatus = penaltyStatus;
    }

    public Integer getDurationHours() {
        return durationHours;
    }

    public void setDurationHours(Integer durationHours) {
        this.durationHours = durationHours;
    }

    public LocalDateTime getDecisionTime() {
        return decisionTime;
    }

    public void setDecisionTime(LocalDateTime decisionTime) {
        this.decisionTime = decisionTime;
    }

    public LocalDateTime getPublishTime() {
        return publishTime;
    }

    public void setPublishTime(LocalDateTime publishTime) {
        this.publishTime = publishTime;
    }

    public Long getOperatorId() {
        return operatorId;
    }

    public void setOperatorId(Long operatorId) {
        this.operatorId = operatorId;
    }

    public Long getNotificationId() {
        return notificationId;
    }

    public void setNotificationId(Long notificationId) {
        this.notificationId = notificationId;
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

    public Integer getAppealCount() {
        return appealCount;
    }

    public void setAppealCount(Integer appealCount) {
        this.appealCount = appealCount;
    }

    public String getAppealReason() {
        return appealReason;
    }

    public void setAppealReason(String appealReason) {
        this.appealReason = appealReason;
    }

    public LocalDateTime getAppealTime() {
        return appealTime;
    }

    public void setAppealTime(LocalDateTime appealTime) {
        this.appealTime = appealTime;
    }

    public Long getOwnerId() {
        return ownerId;
    }

    public void setOwnerId(Long ownerId) {
        this.ownerId = ownerId;
    }
}
