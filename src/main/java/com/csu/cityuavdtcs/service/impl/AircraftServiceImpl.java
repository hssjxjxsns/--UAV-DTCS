package com.csu.cityuavdtcs.service.impl;

import com.csu.cityuavdtcs.entity.UavAircraft;
import com.csu.cityuavdtcs.mapper.UavAircraftMapper;
import com.csu.cityuavdtcs.service.AircraftService;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class AircraftServiceImpl implements AircraftService {
    private final UavAircraftMapper aircraftMapper;

    public AircraftServiceImpl(UavAircraftMapper aircraftMapper) {
        this.aircraftMapper = aircraftMapper;
    }

    @Override
    public UavAircraft create(UavAircraft aircraft) {
        aircraft.setStatus(1);
        aircraftMapper.insert(aircraft);
        return aircraft;
    }

    @Override
    public UavAircraft update(UavAircraft aircraft) {
        aircraftMapper.updateById(aircraft);
        return aircraftMapper.selectById(aircraft.getId());
    }

    @Override
    public void delete(Long id) {
        aircraftMapper.deleteById(id);
    }

    @Override
    public UavAircraft getById(Long id) {
        return aircraftMapper.selectById(id);
    }

    @Override
    public List<UavAircraft> getByOwnerId(Long ownerId) {
        return aircraftMapper.selectByOwnerId(ownerId);
    }

    @Override
    public List<UavAircraft> list(UavAircraft aircraft) {
        return aircraftMapper.selectList(aircraft);
    }

    @Override
    public void updateStatus(Long id, Integer status) {
        aircraftMapper.updateStatusById(id, status);
    }

    @Override
    public Long countByQuery(Long ownerId, String approvalStatus, Integer status, String aircraftType, String keyword, String province) {
        return aircraftMapper.countByQuery(ownerId, approvalStatus, status, aircraftType, keyword, province);
    }

    @Override
    public List<UavAircraft> pageByQuery(Long ownerId, String approvalStatus, Integer status, String aircraftType, String keyword, String province, int offset, int size) {
        return aircraftMapper.selectPageByQuery(ownerId, approvalStatus, status, aircraftType, keyword, province, offset, size);
    }

    @Override
    public Map<String, Object> getAircraftApprovalDetail(Long aircraftId) {
        UavAircraft aircraft = aircraftMapper.selectById(aircraftId);
        if (aircraft == null) {
            return null;
        }

        Map<String, Object> detail = new HashMap<>();
        detail.put("aircraft", aircraft);
        detail.put("approvalStatus", aircraft.getApprovalStatus());
        detail.put("approverId", aircraft.getApproverId());
        detail.put("approveTime", aircraft.getApproveTime());
        detail.put("approveRemark", aircraft.getApproveRemark());

        return detail;
    }
}
