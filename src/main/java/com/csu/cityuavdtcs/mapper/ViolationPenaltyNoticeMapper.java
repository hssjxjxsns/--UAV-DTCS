package com.csu.cityuavdtcs.mapper;

import com.csu.cityuavdtcs.entity.ViolationPenaltyNotice;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Mapper
public interface ViolationPenaltyNoticeMapper {

    int insert(ViolationPenaltyNotice notice);

    ViolationPenaltyNotice selectLatestByViolationRecordId(@Param("violationRecordId") Long violationRecordId);

    List<Map<String, Object>> countByPenaltyType(@Param("startTime") LocalDateTime startTime,
                                                 @Param("endTime") LocalDateTime endTime);

    List<ViolationPenaltyNotice> selectLatestPublished(@Param("limit") Integer limit);

    List<ViolationPenaltyNotice> selectAllByQuery(@Param("penaltyStatus") String penaltyStatus,
                                                    @Param("penaltyTypes") String penaltyTypes);

    ViolationPenaltyNotice selectById(@Param("id") Long id);

    int updateStatus(@Param("id") Long id, @Param("penaltyStatus") String penaltyStatus, @Param("updateTime") java.time.LocalDateTime updateTime);

    List<ViolationPenaltyNotice> selectByOwnerId(@Param("ownerId") Long ownerId);

    int incrementAppealCount(@Param("id") Long id, @Param("appealReason") String appealReason, @Param("appealTime") java.time.LocalDateTime appealTime);

    int updateAppealInfo(@Param("id") Long id, @Param("penaltyStatus") String penaltyStatus,
                       @Param("appealReason") String appealReason, @Param("appealTime") java.time.LocalDateTime appealTime,
                       @Param("appealCount") Integer appealCount);

    List<ViolationPenaltyNotice> selectAll();
}
