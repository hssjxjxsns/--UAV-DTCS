package com.csu.cityuavdtcs.service;

import com.csu.cityuavdtcs.entity.AirspaceApplication;

import java.util.List;

public interface AirspaceApplicationService {
    AirspaceApplication create(AirspaceApplication application);
    AirspaceApplication update(AirspaceApplication application);
    void delete(Long id);
    AirspaceApplication getById(Long id);
    List<AirspaceApplication> getByApplicantId(Long applicantId);
    List<AirspaceApplication> getPendingApplications();
    void approve(Long id, Long approverId, String status, String remark);
    List<AirspaceApplication> list(AirspaceApplication application);

    Long countByQuery(Long applicantId, String status, String type);
    List<AirspaceApplication> pageByQuery(Long applicantId, String status, String type, int offset, int size);
}
