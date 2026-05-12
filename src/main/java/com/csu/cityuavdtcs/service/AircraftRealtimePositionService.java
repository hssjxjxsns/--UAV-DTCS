package com.csu.cityuavdtcs.service;

import com.csu.cityuavdtcs.entity.AircraftRealtimePosition;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public interface AircraftRealtimePositionService {
    
    void addPosition(AircraftRealtimePosition position);
    
    void addPositions(List<AircraftRealtimePosition> positions);
    
    AircraftRealtimePosition getById(Long id);
    
    List<AircraftRealtimePosition> getByAircraftId(Long aircraftId);
    
    /**
     * 查询最近N秒内的飞行器实时位置（每个飞行器只取最新一条）
     */
    List<AircraftRealtimePosition> getLatestPositions(int seconds);
    
    /**
     * 查询指定飞行器的轨迹
     */
    List<AircraftRealtimePosition> getTrajectory(Long aircraftId, LocalDateTime startTime, LocalDateTime endTime);
    
    void deleteByAircraftId(Long aircraftId);
    
    void cleanOldRecords(int days);
    
    /**
     * 获取最近5秒的实时位置数据，并检测异常飞行器
     * 返回包含位置数据和异常检测结果的Map
     */
    Map<String, Object> getLatestPositionsDetectAnomalies();
}
