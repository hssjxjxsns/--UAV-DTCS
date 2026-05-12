package com.csu.cityuavdtcs.mapper;

import com.csu.cityuavdtcs.entity.UavTask;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Mapper
public interface UavTaskMapper {
    int insert(UavTask task);
    int updateById(UavTask task);
    int deleteById(Long id);
    UavTask selectById(Long id);
    List<UavTask> selectByCreatorId(Long creatorId);
    List<UavTask> selectForCommunity(@Param("creatorId") Long creatorId);
    List<UavTask> selectList(UavTask task);
    int updateStatusById(@Param("id") Long id, @Param("status") String status);
    int updateProgressById(@Param("id") Long id, @Param("progress") Integer progress);

    Long countByQuery(@Param("creatorId") Long creatorId,
                      @Param("taskName") String taskName,
                      @Param("taskType") String taskType,
                      @Param("status") String status,
                      @Param("approvalStatus") String approvalStatus,
                      @Param("province") String province);

    List<UavTask> selectPageByQuery(@Param("creatorId") Long creatorId,
                                    @Param("taskName") String taskName,
                                    @Param("taskType") String taskType,
                                    @Param("status") String status,
                                    @Param("approvalStatus") String approvalStatus,
                                    @Param("province") String province,
                                    @Param("offset") int offset,
                                    @Param("size") int size);

    // 按任务类型统计
    List<Map<String, Object>> countByTaskType(@Param("startTime") LocalDateTime startTime,
                                              @Param("endTime") LocalDateTime endTime);

    // 统计当前时间段内预计飞行的飞行器数量
    Long countExpectedAircraft(@Param("now") LocalDateTime now);

    // 统计今日待执行计划数（已审批但未开始的任务）
    Long countPendingTasks(@Param("startTime") LocalDateTime startTime, @Param("endTime") LocalDateTime endTime);

    // 查询当前时间段内已审批的任务（包含飞行器和空域信息）
    List<UavTask> selectActiveTasks(@Param("now") LocalDateTime now, @Param("province") String province);

    // 根据飞行器ID和当前时间查询正在执行的任务
    UavTask selectActiveTaskByAircraftId(@Param("aircraftId") Long aircraftId, @Param("now") LocalDateTime now);
    
    // 根据飞行器ID和当前时间查询正在执行的任务列表（返回Map用于地理围栏检测）
    List<Map<String, Object>> selectActiveTasksByAircraftId(@Param("aircraftId") Long aircraftId, @Param("now") LocalDateTime now);

    // 根据飞行器ID查询最近执行的任务（用于追加轨迹）
    UavTask selectLatestTaskByAircraftId(@Param("aircraftId") Long aircraftId);

    // ========== 真实航线相关 ==========

    // 查询正在执行的任务（用于三维大屏展示）
    List<UavTask> selectExecutingTasks(@Param("province") String province);

    // 追加真实航线坐标点（包含高度，格式: [lng,lat,alt]）
    int appendRoutePoint(@Param("id") Long id, @Param("pointJson") String pointJson);

    // 清空真实航线信息（任务开始时）
    int clearRealRoutePoints(@Param("id") Long id);

    // ========== 空间并发检测 ==========

    // 统计指定坐标和时间范围内的并发任务数
    Long countSpatialConcurrentTasks(@Param("lat") Double lat,
                                     @Param("lng") Double lng,
                                     @Param("radiusKm") Double radiusKm,
                                     @Param("startTime") LocalDateTime startTime,
                                     @Param("endTime") LocalDateTime endTime,
                                     @Param("excludeTaskId") Long excludeTaskId);

    // 统计当天已完成的任务数量（用于三维大屏展示）
    Long countCompletedToday(@Param("startTime") LocalDateTime startTime,
                             @Param("endTime") LocalDateTime endTime,
                             @Param("province") String province);

    // 统计今日飞行次数（已完成的任务数）
    Long countTodayFlights(@Param("startTime") LocalDateTime startTime,
                           @Param("endTime") LocalDateTime endTime);

    // 统计今日总飞行时长（分钟）
    Long sumTodayFlightDuration(@Param("startTime") LocalDateTime startTime,
                                @Param("endTime") LocalDateTime endTime);

    // 查询待审批任务
    List<UavTask> selectPending();

    // 统计待审核任务数（approval_status = 'PENDING'）
    Long countPendingApproval();

    // 查询活跃任务（用于冲突预测）
    List<UavTask> selectActive();
}
