package com.csu.cityuavdtcs.mapper;

import com.csu.cityuavdtcs.dto.FlightLogDetailDTO;
import com.csu.cityuavdtcs.entity.FlightLog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface FlightLogMapper {
    int insert(FlightLog log);
    FlightLog selectById(Long id);
    List<FlightLog> selectByTaskId(Long taskId);
    List<FlightLog> selectByAircraftId(Long aircraftId);
    List<FlightLog> selectByPilotId(Long pilotId);
    List<FlightLog> selectList(FlightLog log);
    List<FlightLog> selectAll();  // 用于向量库初始化
    List<FlightLogDetailDTO> selectDetailList();
    Long countDetailList();
    List<FlightLogDetailDTO> selectDetailPage(@Param("offset") int offset, @Param("size") int size);

    // 按时间范围查询飞行日志
    List<FlightLog> selectByTimeRange(@Param("startTime") LocalDateTime startTime,
                                       @Param("endTime") LocalDateTime endTime);
}
