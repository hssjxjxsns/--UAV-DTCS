package com.csu.cityuavdtcs.service;

import com.csu.cityuavdtcs.entity.TaskNotification;
import com.csu.cityuavdtcs.common.PageResult;

import java.util.List;

public interface NotificationService {
    TaskNotification create(TaskNotification notification);
    void delete(Long id);
    TaskNotification getById(Long id);
    List<TaskNotification> getByUserId(Long userId);
    List<TaskNotification> getUnreadByUserId(Long userId);
    void markAsRead(Long id);
    void markAllAsRead(Long userId);
    Long getUnreadCount(Long userId);

    PageResult<TaskNotification> getMyPage(Long userId, int page, int size, String keyword, String type, String readStatus);
}
