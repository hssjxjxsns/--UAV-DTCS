package com.csu.cityuavdtcs.entity;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class UserNotificationRead {
    private Long id;
    private Long notificationId;
    private Long userId;
    private Integer isRead; // 0-未读 1-已读
    private LocalDateTime readTime;
    private LocalDateTime createTime;
}
