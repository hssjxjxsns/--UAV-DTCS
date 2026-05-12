package com.csu.cityuavdtcs.mapper;

import com.csu.cityuavdtcs.entity.UavAircraft;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface UavAircraftMapper {
    int insert(UavAircraft aircraft);
    int updateById(UavAircraft aircraft);
    int deleteById(Long id);
    UavAircraft selectById(Long id);
    List<UavAircraft> selectByOwnerId(Long ownerId);
    List<UavAircraft> selectList(UavAircraft aircraft);
    int updateStatusById(@Param("id") Long id, @Param("status") Integer status);

    UavAircraft selectByAircraftNo(@Param("aircraftNo") String aircraftNo);

    int updateNoFlyUntil(@Param("id") Long id, @Param("noFlyUntil") java.time.LocalDateTime noFlyUntil);

    Long countByQuery(@Param("ownerId") Long ownerId,
                      @Param("approvalStatus") String approvalStatus,
                      @Param("status") Integer status,
                      @Param("aircraftType") String aircraftType,
                      @Param("keyword") String keyword,
                      @Param("province") String province);

    List<UavAircraft> selectPageByQuery(@Param("ownerId") Long ownerId,
                                        @Param("approvalStatus") String approvalStatus,
                                        @Param("status") Integer status,
                                        @Param("aircraftType") String aircraftType,
                                        @Param("keyword") String keyword,
                                        @Param("province") String province,
                                        @Param("offset") int offset,
                                        @Param("size") int size);

    // 按审批状态查询飞行器
    List<UavAircraft> selectByApprovalStatus(@Param("approvalStatus") String approvalStatus);

    // 统计待审核飞行器数（approval_status = 'PENDING'）
    Long countPendingApproval();
}
