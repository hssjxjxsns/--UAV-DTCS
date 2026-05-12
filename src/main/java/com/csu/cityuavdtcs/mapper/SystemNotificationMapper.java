package com.csu.cityuavdtcs.mapper;

import com.csu.cityuavdtcs.entity.SystemNotification;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface SystemNotificationMapper {
    int insert(SystemNotification notification);

    int updateById(SystemNotification notification);

    int deleteById(Long id);

    SystemNotification selectById(Long id);

    List<SystemNotification> selectList(SystemNotification notification);

    List<SystemNotification> selectActiveForUser(@Param("userId") Long userId);

    int updateReadCount(@Param("id") Long id);

    int incrementReadCount(@Param("id") Long id);

    // 监控页面专用方法
    List<SystemNotification> selectByAircraftId(@Param("aircraftId") Long aircraftId);
}
