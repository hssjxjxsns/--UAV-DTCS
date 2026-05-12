package com.csu.cityuavdtcs.service.impl;

import com.csu.cityuavdtcs.entity.AirspaceApplication;
import com.csu.cityuavdtcs.mapper.AirspaceApplicationMapper;
import com.csu.cityuavdtcs.service.AirspaceApplicationService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class AirspaceApplicationServiceImpl implements AirspaceApplicationService {
    private final AirspaceApplicationMapper applicationMapper;

    public AirspaceApplicationServiceImpl(AirspaceApplicationMapper applicationMapper) {
        this.applicationMapper = applicationMapper;
    }

    @Override
    public AirspaceApplication create(AirspaceApplication application) {
        application.setStatus("PENDING");
        applicationMapper.insert(application);
        return application;
    }

    @Override
    public AirspaceApplication update(AirspaceApplication application) {
        applicationMapper.updateById(application);
        return applicationMapper.selectById(application.getId());
    }

    @Override
    public void delete(Long id) {
        applicationMapper.deleteById(id);
    }

    @Override
    public AirspaceApplication getById(Long id) {
        return applicationMapper.selectById(id);
    }

    @Override
    public List<AirspaceApplication> getByApplicantId(Long applicantId) {
        return applicationMapper.selectByApplicantId(applicantId);
    }

    @Override
    public List<AirspaceApplication> getPendingApplications() {
        return applicationMapper.selectByStatus("PENDING");
    }

    @Override
    public void approve(Long id, Long approverId, String status, String remark) {
        applicationMapper.approveApplication(id, approverId, status, remark);
    }

    @Override
    public List<AirspaceApplication> list(AirspaceApplication application) {
        return applicationMapper.selectList(application);
    }

    @Override
    public Long countByQuery(Long applicantId, String status, String type) {
        return applicationMapper.countByQuery(applicantId, status, type);
    }

    @Override
    public List<AirspaceApplication> pageByQuery(Long applicantId, String status, String type, int offset, int size) {
        return applicationMapper.selectPageByQuery(applicantId, status, type, offset, size);
    }
}
