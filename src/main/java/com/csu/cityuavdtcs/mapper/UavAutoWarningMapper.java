package com.csu.cityuavdtcs.mapper;

import com.csu.cityuavdtcs.entity.UavAutoWarning;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface UavAutoWarningMapper {
    
    void insert(UavAutoWarning warning);
    
    void updateById(UavAutoWarning warning);
    
    void deleteById(@Param("id") Long id);
    
    UavAutoWarning selectById(@Param("id") Long id);
    
    List<UavAutoWarning> selectActiveList();
    
    List<UavAutoWarning> selectByStatus(@Param("status") String status);
    
    List<UavAutoWarning> selectByAircraftId(@Param("aircraftId") Long aircraftId);
    
    List<UavAutoWarning> selectByWarningType(@Param("warningType") String warningType);
    
    /**
     * 查询某飞行器最近的活跃预警（5分钟内）
     */
    UavAutoWarning selectLatestActiveByAircraftAndType(
        @Param("aircraftId") Long aircraftId,
        @Param("aircraftNo") String aircraftNo,
        @Param("warningType") String warningType,
        @Param("sinceTime") LocalDateTime sinceTime
    );
    
    /**
     * 更新预警状态
     */
    void updateStatus(@Param("id") Long id, @Param("status") String status, 
                      @Param("handlerId") Long handlerId, @Param("handleRemark") String handleRemark);
    
    /**
     * 批量更新过期预警状态
     */
    void updateExpiredToResolved(@Param("beforeTime") LocalDateTime beforeTime);
    
    /**
     * 统计活跃预警数量
     */
    long countActive();
    
    /**
     * 按预警类型统计数量
     */
    long countByType(@Param("warningType") String warningType);
    
    /**
     * 按预警等级统计活跃预警数量
     */
    long countActiveByLevel(@Param("warningLevel") String warningLevel);

    /**
     * 按状态统计数量
     */
    long countByStatus(@Param("status") String status);

    /**
     * 分页查询预警列表
     */
    List<UavAutoWarning> selectPage(@Param("offset") int offset, @Param("limit") int limit,
                                    @Param("warningType") String warningType,
                                    @Param("warningLevel") String warningLevel,
                                    @Param("status") String status);

    /**
     * 统计预警总数（用于分页）
     */
    long countByCondition(@Param("warningType") String warningType,
                        @Param("warningLevel") String warningLevel,
                        @Param("status") String status);

    // 查询活跃预警
    List<UavAutoWarning> selectActive();

    // 按时间范围查询预警
    List<UavAutoWarning> selectByTimeRange(@Param("startTime") LocalDateTime startTime,
                                          @Param("endTime") LocalDateTime endTime);
}
