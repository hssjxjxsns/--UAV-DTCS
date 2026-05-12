package com.csu.cityuavdtcs.mapper;

import com.csu.cityuavdtcs.entity.TaskNotification;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface TaskNotificationMapper {
    int insert(TaskNotification notification);
    int updateById(TaskNotification notification);
    int deleteById(Long id);
    TaskNotification selectById(Long id);
    List<TaskNotification> selectByUserId(Long userId);
    List<TaskNotification> selectUnreadByUserId(Long userId);
    int markAsRead(Long id);
    int markAllAsRead(Long userId);

    Long countByUserId(@Param("userId") Long userId,
                       @Param("type") String type,
                       @Param("keyword") String keyword,
                       @Param("readStatus") String readStatus);

    List<TaskNotification> selectByUserIdPage(@Param("userId") Long userId,
                                              @Param("type") String type,
                                              @Param("keyword") String keyword,
                                              @Param("readStatus") String readStatus,
                                              @Param("offset") int offset,
                                              @Param("size") int size);
}
