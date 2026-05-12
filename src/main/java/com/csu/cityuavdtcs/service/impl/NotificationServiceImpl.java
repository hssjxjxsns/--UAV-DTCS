package com.csu.cityuavdtcs.service.impl;

import com.csu.cityuavdtcs.entity.TaskNotification;
import com.csu.cityuavdtcs.mapper.TaskNotificationMapper;
import com.csu.cityuavdtcs.service.NotificationService;
import com.csu.cityuavdtcs.common.PageResult;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class NotificationServiceImpl implements NotificationService {
    private final TaskNotificationMapper notificationMapper;

    public NotificationServiceImpl(TaskNotificationMapper notificationMapper) {
        this.notificationMapper = notificationMapper;
    }

    @Override
    public TaskNotification create(TaskNotification notification) {
        notification.setIsRead(0);
        notificationMapper.insert(notification);
        return notification;
    }

    @Override
    public void delete(Long id) {
        notificationMapper.deleteById(id);
    }

    @Override
    public TaskNotification getById(Long id) {
        return notificationMapper.selectById(id);
    }

    @Override
    public List<TaskNotification> getByUserId(Long userId) {
        return notificationMapper.selectByUserId(userId);
    }

    @Override
    public List<TaskNotification> getUnreadByUserId(Long userId) {
        return notificationMapper.selectUnreadByUserId(userId);
    }

    @Override
    public void markAsRead(Long id) {
        notificationMapper.markAsRead(id);
    }

    @Override
    public void markAllAsRead(Long userId) {
        notificationMapper.markAllAsRead(userId);
    }

    @Override
    public Long getUnreadCount(Long userId) {
        return (long) notificationMapper.selectUnreadByUserId(userId).size();
    }

    @Override
    public PageResult<TaskNotification> getMyPage(Long userId, int page, int size, String keyword, String type, String readStatus) {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(size, 1), 100);
        int offset = (safePage - 1) * safeSize;
        Long total = notificationMapper.countByUserId(userId, type, keyword, readStatus);
        List<TaskNotification> list = notificationMapper.selectByUserIdPage(userId, type, keyword, readStatus, offset, safeSize);
        return new PageResult<>(total == null ? 0L : total, list);
    }
}
