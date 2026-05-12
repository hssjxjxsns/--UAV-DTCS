package com.csu.cityuavdtcs.mapper;

import com.csu.cityuavdtcs.entity.AirspaceApplication;
import org.apache.ibatis.annotations.Mapper;

import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface AirspaceApplicationMapper {
    int insert(AirspaceApplication application);
    int updateById(AirspaceApplication application);
    int deleteById(Long id);
    AirspaceApplication selectById(Long id);
    List<AirspaceApplication> selectByApplicantId(Long applicantId);
    List<AirspaceApplication> selectByStatus(String status);
    List<AirspaceApplication> selectList(AirspaceApplication application);
    int updateStatusById(Long id, String status);
    int approveApplication(Long id, Long approverId, String status, String remark);

    Long countByQuery(@Param("applicantId") Long applicantId,
                      @Param("status") String status,
                      @Param("type") String type);

    List<AirspaceApplication> selectPageByQuery(@Param("applicantId") Long applicantId,
                                                @Param("status") String status,
                                                @Param("type") String type,
                                                @Param("offset") int offset,
                                                @Param("size") int size);
}
