package com.csu.cityuavdtcs.mapper;

import com.csu.cityuavdtcs.entity.AircraftRealtimePosition;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface AircraftRealtimePositionMapper {
    
    int insert(AircraftRealtimePosition position);
    
    int batchInsert(@Param("list") List<AircraftRealtimePosition> positions);
    
    AircraftRealtimePosition getById(@Param("id") Long id);
    
    List<AircraftRealtimePosition> getByAircraftId(@Param("aircraftId") Long aircraftId);
    
    /**
     * 查询指定时间范围内的实时位置数据
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return 位置列表
     */
    List<AircraftRealtimePosition> selectByTimeRange(
        @Param("startTime") LocalDateTime startTime,
        @Param("endTime") LocalDateTime endTime
    );
    
    /**
     * 查询每个飞行器最靠近当前时间的位置
     * @param startTime 起始时间（只查询此时间之后的数据）
     * @param now 当前时间（record_time <= now）
     * @return 飞行器位置列表（每个飞行器最靠近当前时间的位置）
     */
    List<AircraftRealtimePosition> selectLatestInTimeRange(
        @Param("startTime") LocalDateTime startTime,
        @Param("now") LocalDateTime now
    );
    
    /**
     * 查询指定飞行器在时间范围内的所有轨迹点（按时间排序）
     */
    List<AircraftRealtimePosition> selectTrajectoryByAircraftId(
        @Param("aircraftId") Long aircraftId,
        @Param("startTime") LocalDateTime startTime,
        @Param("endTime") LocalDateTime endTime
    );
    
    int deleteByAircraftId(@Param("aircraftId") Long aircraftId);
    
    int deleteOldRecords(@Param("beforeTime") LocalDateTime beforeTime);

    /**
     * 统计最近N秒内有位置更新的飞行器数量（在线飞行器数）
     */
    Long countOnlineAircraft(@Param("startTime") LocalDateTime startTime);

    /**
     * 查询最近N秒内有位置更新的飞行器列表（在线飞行器）
     */
    List<AircraftRealtimePosition> selectOnlineAircraft(@Param("startTime") LocalDateTime startTime);

    /**
     * 统计指定飞行器在最近N秒内是否有位置更新（用于判断飞行器是否在线）
     */
    Long countOnlineAircraftByAircraftId(@Param("startTime") LocalDateTime startTime, @Param("aircraftId") Long aircraftId);

    // 查询所有位置
    List<AircraftRealtimePosition> selectAll();

    // 查询飞行中的飞行器
    List<AircraftRealtimePosition> selectFlying();
}
