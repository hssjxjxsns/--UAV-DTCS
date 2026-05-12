package com.csu.cityuavdtcs.service;

import com.csu.cityuavdtcs.entity.UavAircraft;

import java.util.List;
import java.util.Map;

public interface AircraftService {
    UavAircraft create(UavAircraft aircraft);
    UavAircraft update(UavAircraft aircraft);
    void delete(Long id);
    UavAircraft getById(Long id);
    List<UavAircraft> getByOwnerId(Long ownerId);
    List<UavAircraft> list(UavAircraft aircraft);
    void updateStatus(Long id, Integer status);

    Long countByQuery(Long ownerId, String approvalStatus, Integer status, String aircraftType, String keyword, String province);
    List<UavAircraft> pageByQuery(Long ownerId, String approvalStatus, Integer status, String aircraftType, String keyword, String province, int offset, int size);

    // 审批详情
    Map<String, Object> getAircraftApprovalDetail(Long aircraftId);
}
