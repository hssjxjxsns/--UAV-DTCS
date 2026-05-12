package com.csu.cityuavdtcs.service;

import com.csu.cityuavdtcs.entity.SystemNotification;
import com.csu.cityuavdtcs.entity.UserNotificationRead;

import java.util.List;

public interface SystemNotificationService {
    SystemNotification create(SystemNotification notification);

    SystemNotification update(SystemNotification notification);

    void delete(Long id);

    SystemNotification getById(Long id);

    List<SystemNotification> list(SystemNotification notification);

    List<SystemNotification> getActiveForUser(Long userId);

    void markAsRead(Long notificationId, Long userId);

    void markAllAsRead(Long userId);

    List<UserNotificationRead> getUnreadByUserId(Long userId);

    SystemNotification sendToAll(String title, String content, String type, Long publishedBy);

    // 监控页面专用方法
    List<SystemNotification> getNotificationsByAircraftId(Long aircraftId);
}
