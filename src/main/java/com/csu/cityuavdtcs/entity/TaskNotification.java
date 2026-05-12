package com.csu.cityuavdtcs.entity;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class TaskNotification {
    private Long id;
    private Long userId;
    private String notificationType; // TASK-任务 APPROVAL-审批 RISK-风险 SCHEDULE-日程
    private String title;
    private String content;
    private Long relatedId;
    private Integer isRead;
    private LocalDateTime readTime;
    private LocalDateTime createTime;
}
