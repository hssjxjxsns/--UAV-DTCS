package com.csu.cityuavdtcs.service.impl;

import com.csu.cityuavdtcs.entity.LandingPoint;
import com.csu.cityuavdtcs.mapper.LandingPointMapper;
import com.csu.cityuavdtcs.service.LandingPointService;
import com.csu.cityuavdtcs.service.ProvinceResolverService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class LandingPointServiceImpl implements LandingPointService {
    private final LandingPointMapper pointMapper;
    private final ProvinceResolverService provinceResolverService;

    public LandingPointServiceImpl(LandingPointMapper pointMapper, ProvinceResolverService provinceResolverService) {
        this.pointMapper = pointMapper;
        this.provinceResolverService = provinceResolverService;
    }

    @Override
    public LandingPoint create(LandingPoint point) {
        fillProvince(point);
        pointMapper.insert(point);
        return point;
    }

    @Override
    public LandingPoint update(LandingPoint point) {
        fillProvince(point);
        pointMapper.updateById(point);
        return pointMapper.selectById(point.getId());
    }

    @Override
    public void delete(Long id) {
        pointMapper.deleteById(id);
    }

    @Override
    public LandingPoint getById(Long id) {
        return pointMapper.selectById(id);
    }

    @Override
    public List<LandingPoint> getByOperatorId(Long operatorId) {
        return pointMapper.selectByOperatorId(operatorId);
    }

    @Override
    public List<LandingPoint> list(LandingPoint point) {
        return pointMapper.selectList(point);
    }

    @Override
    public List<LandingPoint> search(LandingPoint point) {
        return pointMapper.selectByKeyword(point);
    }

    @Override
    public List<LandingPoint> getEnabled() {
        return pointMapper.selectEnabled();
    }

    @Override
    public LandingPoint approve(Long id, String approvalStatus, String remarks, Long approverId) {
        LandingPoint point = pointMapper.selectById(id);
        if (point != null) {
            fillProvince(point);
            point.setApprovalStatus(approvalStatus);
            point.setApproveRemark(remarks);
            point.setApproverId(approverId);
            point.setApproveTime(java.time.LocalDateTime.now());
            // 审批通过时启用起降地，拒绝时禁用
            if ("APPROVED".equals(approvalStatus)) {
                point.setStatus(1);
            } else if ("REJECTED".equals(approvalStatus)) {
                point.setStatus(0);
            }
            pointMapper.updateById(point);
        }
        return point;
    }

    @Override
    public List<LandingPoint> getPending() {
        return pointMapper.selectPending();
    }

    private void fillProvince(LandingPoint point) {
        if (point == null) return;
        String province = point.getProvince();
        if (province == null || province.isEmpty()) {
            if (point.getLongitude() != null && point.getLatitude() != null) {
                String resolved = provinceResolverService.resolveProvince(point.getLongitude(), point.getLatitude());
                if (resolved != null && !resolved.isEmpty()) {
                    point.setProvince(resolved);
                }
            }
        }
    }
}
