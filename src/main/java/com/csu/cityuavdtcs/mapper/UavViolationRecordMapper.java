package com.csu.cityuavdtcs.mapper;

import com.csu.cityuavdtcs.entity.UavViolationRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface UavViolationRecordMapper {
    
    int insert(UavViolationRecord record);
    
    int updateById(UavViolationRecord record);
    
    int deleteById(Long id);
    
    UavViolationRecord selectById(Long id);
    
    List<UavViolationRecord> selectList(UavViolationRecord record);
    
    // 统计指定时间范围内的违规记录数
    Long countByTimeRange(@Param("startTime") LocalDateTime startTime, 
                          @Param("endTime") LocalDateTime endTime,
                          @Param("province") String province);
    
    // 统计未处理的违规记录数
    Long countPending(@Param("province") String province);
    
    // 查询未处理的违规记录
    List<UavViolationRecord> selectPending(@Param("province") String province);
    
    // 查询当天所有违规记录（包括已处理和未处理）
    List<UavViolationRecord> selectTodayAll(@Param("startTime") LocalDateTime startTime, 
                                             @Param("endTime") LocalDateTime endTime);
    
    // 查询监控面板需要的违规记录：所有未处理的 + 今天已处理的
    List<UavViolationRecord> selectForMonitor(@Param("todayStart") LocalDateTime todayStart, 
                                               @Param("todayEnd") LocalDateTime todayEnd);

    // 统计今日发生的违规总数（违规时间在今天）
    Long countTodayTotal(@Param("todayStart") LocalDateTime todayStart, 
                         @Param("todayEnd") LocalDateTime todayEnd);

    // 统计今日发生且已处理的数量（违规时间在今天且已处理）
    Long countTodayProcessed(@Param("todayStart") LocalDateTime todayStart, 
                             @Param("todayEnd") LocalDateTime todayEnd);
    
    // 按违规类型统计
    List<java.util.Map<String, Object>> countByViolationType(@Param("startTime") LocalDateTime startTime,
                                                              @Param("endTime") LocalDateTime endTime);
    
    // 检查飞行器在指定时间段内是否已有相同类型的违规记录（避免重复记录）
    Long countByAircraftAndType(@Param("aircraftId") Long aircraftId,
                                 @Param("aircraftNo") String aircraftNo,
                                 @Param("violationType") String violationType,
                                 @Param("startTime") LocalDateTime startTime,
                                 @Param("endTime") LocalDateTime endTime);

    // 追加轨迹坐标点
    int appendRoutePoint(@Param("id") Long id, @Param("pointJson") String pointJson);

    // 根据飞行器编号和违规类型查询最近的违规记录
    UavViolationRecord selectLatestByAircraftNoAndType(@Param("aircraftNo") String aircraftNo,
                                                        @Param("violationType") String violationType,
                                                        @Param("startTime") LocalDateTime startTime);

    // 更新处理状态
    int updateProcessedStatus(@Param("id") Long id, @Param("isProcessed") Integer isProcessed, @Param("handlerId") Long handlerId);

    // 更新黑飞标记
    int updateBlackFlyStatus(@Param("id") Long id, @Param("isBlackFly") Integer isBlackFly);

    // 统计黑飞数量
    Long countBlackFly(@Param("province") String province);

    // 判断飞行器是否已被标记为黑飞
    Long countBlackFlyByAircraft(@Param("aircraftId") Long aircraftId, @Param("aircraftNo") String aircraftNo);

    // 查询黑飞列表
    List<UavViolationRecord> selectBlackFlyList(@Param("province") String province);

    // 按用户ID查询违规记录
    List<UavViolationRecord> selectByUserId(Long userId);

    // 查询最近的违规记录
    List<UavViolationRecord> selectRecent(@Param("days") int days);
}
