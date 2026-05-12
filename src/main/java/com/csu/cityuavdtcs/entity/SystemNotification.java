package com.csu.cityuavdtcs.entity;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class SystemNotification {
    private Long id;
    private String title;
    private String notificationType; // SYSTEM-系统公告 MAINTENANCE-维护通知 URGENT-紧急通知 UPDATE-更新说明 WARNING-警告 INFO-信息 COMMAND-指令 EMERGENCY-紧急
    private String content;
    private String attachments; // JSON格式
    private String targetType; // ALL-全部用户 PERSONAL-个人用户 AIRCRAFT-指定飞行器
    private Long targetUserId; // 目标用户ID（当targetType为PERSONAL时使用）
    private Long targetAircraftId; // 目标飞行器ID（当targetType为AIRCRAFT时使用）
    private Long warningId; // 关联的预警ID（可选）
    private Integer priority; // 1-普通 2-重要 3-紧急
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private Integer isPopup; // 0-否 1-是
    private Long publishedBy;
    private LocalDateTime publishedTime;
    private Integer readCount;
    private Integer status;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;

    // 非数据库字段：目标用户显示名
    private String targetUserName;
}
