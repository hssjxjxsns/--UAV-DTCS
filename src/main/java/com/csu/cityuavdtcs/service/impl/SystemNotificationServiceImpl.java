package com.csu.cityuavdtcs.service.impl;

import com.csu.cityuavdtcs.entity.SystemNotification;
import com.csu.cityuavdtcs.entity.UserNotificationRead;
import com.csu.cityuavdtcs.mapper.SystemNotificationMapper;
import com.csu.cityuavdtcs.mapper.UserNotificationReadMapper;
import com.csu.cityuavdtcs.service.SystemNotificationService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class SystemNotificationServiceImpl implements SystemNotificationService {
    private final SystemNotificationMapper notificationMapper;
    private final UserNotificationReadMapper userNotificationReadMapper;

    public SystemNotificationServiceImpl(SystemNotificationMapper notificationMapper,
                                       UserNotificationReadMapper userNotificationReadMapper) {
        this.notificationMapper = notificationMapper;
        this.userNotificationReadMapper = userNotificationReadMapper;
    }

    @Override
    public SystemNotification create(SystemNotification notification) {
        if ("PERSONAL".equals(notification.getTargetType()) && notification.getTargetUserId() == null) {
            throw new IllegalArgumentException("个人用户通知必须指定目标账户");
        }
        if (!"PERSONAL".equals(notification.getTargetType())) {
            notification.setTargetUserId(null);
        }
        notificationMapper.insert(notification);
        return notification;
    }

    @Override
    public SystemNotification update(SystemNotification notification) {
        notificationMapper.updateById(notification);
        return notificationMapper.selectById(notification.getId());
    }

    @Override
    @Transactional
    public void delete(Long id) {
        userNotificationReadMapper.deleteByNotificationId(id);
        notificationMapper.deleteById(id);
    }

    @Override
    public SystemNotification getById(Long id) {
        return notificationMapper.selectById(id);
    }

    @Override
    public List<SystemNotification> list(SystemNotification notification) {
        return notificationMapper.selectList(notification);
    }

    @Override
    public List<SystemNotification> getActiveForUser(Long userId) {
        return notificationMapper.selectActiveForUser(userId);
    }

    @Override
    @Transactional
    public void markAsRead(Long notificationId, Long userId) {
        UserNotificationRead readRecord = userNotificationReadMapper.selectByUserAndNotification(userId, notificationId);
        if (readRecord == null) {
            readRecord = new UserNotificationRead();
            readRecord.setNotificationId(notificationId);
            readRecord.setUserId(userId);
            readRecord.setIsRead(1);
            readRecord.setReadTime(LocalDateTime.now());
            userNotificationReadMapper.insert(readRecord);
            notificationMapper.incrementReadCount(notificationId);
        } else if (readRecord.getIsRead() == 0) {
            userNotificationReadMapper.updateReadStatus(notificationId, userId);
            notificationMapper.incrementReadCount(notificationId);
        }
    }

    @Override
    @Transactional
    public void markAllAsRead(Long userId) {
        List<UserNotificationRead> unreadList = userNotificationReadMapper.selectUnreadByUserId(userId);
        for (UserNotificationRead read : unreadList) {
            userNotificationReadMapper.updateReadStatus(read.getNotificationId(), userId);
            notificationMapper.incrementReadCount(read.getNotificationId());
        }
    }

    @Override
    public List<UserNotificationRead> getUnreadByUserId(Long userId) {
        return userNotificationReadMapper.selectUnreadByUserId(userId);
    }

    @Override
    public SystemNotification sendToAll(String title, String content, String type, Long publishedBy) {
        try {
            System.out.println("=== 发送全员通知 ===");
            System.out.println("标题: " + title);
            System.out.println("内容: " + content);
            System.out.println("类型: " + type);
            System.out.println("发布人: " + publishedBy);

            SystemNotification notification = new SystemNotification();
            notification.setTitle(title);
            notification.setContent(content);
            notification.setNotificationType(type);
            notification.setTargetType("ALL");
            notification.setPriority(2);
            notification.setStartTime(java.time.LocalDateTime.now());
            notification.setEndTime(java.time.LocalDateTime.now().plusDays(30));
            notification.setIsPopup(1);
            notification.setPublishedBy(publishedBy);
            notification.setPublishedTime(java.time.LocalDateTime.now());
            notification.setReadCount(0);
            notification.setStatus(1);
            notification.setCreateTime(java.time.LocalDateTime.now());
            notification.setUpdateTime(java.time.LocalDateTime.now());

            int result = notificationMapper.insert(notification);
            System.out.println("插入结果: " + result);
            System.out.println("通知ID: " + notification.getId());

            return notification;
        } catch (Exception e) {
            System.out.println("发送通知失败: " + e.getMessage());
            e.printStackTrace();
            throw new RuntimeException(e);
        }
    }

    @Override
    public List<SystemNotification> getNotificationsByAircraftId(Long aircraftId) {
        return notificationMapper.selectByAircraftId(aircraftId);
    }
}
