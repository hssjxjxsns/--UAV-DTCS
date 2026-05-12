package com.csu.cityuavdtcs.service;

import com.csu.cityuavdtcs.entity.LandingPoint;

import java.util.List;

public interface LandingPointService {
    LandingPoint create(LandingPoint point);
    LandingPoint update(LandingPoint point);
    void delete(Long id);
    LandingPoint getById(Long id);
    List<LandingPoint> getByOperatorId(Long operatorId);
    List<LandingPoint> list(LandingPoint point);
    List<LandingPoint> search(LandingPoint point);
    List<LandingPoint> getEnabled();
    LandingPoint approve(Long id, String approvalStatus, String remarks, Long approverId);
    List<LandingPoint> getPending();
}
