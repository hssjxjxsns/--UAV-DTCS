package com.csu.cityuavdtcs.mapper;

import com.csu.cityuavdtcs.entity.UserNotificationRead;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface UserNotificationReadMapper {
    int insert(UserNotificationRead read);

    int updateReadStatus(@Param("notificationId") Long notificationId, @Param("userId") Long userId);

    UserNotificationRead selectByUserAndNotification(@Param("userId") Long userId, @Param("notificationId") Long notificationId);

    List<UserNotificationRead> selectUnreadByUserId(@Param("userId") Long userId);

    List<UserNotificationRead> selectByUserId(@Param("userId") Long userId);

    int deleteByNotificationId(Long notificationId);
}
