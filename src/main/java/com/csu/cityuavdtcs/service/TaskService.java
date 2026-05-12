package com.csu.cityuavdtcs.service;

import com.csu.cityuavdtcs.entity.UavTask;

import java.util.List;

public interface TaskService {
    UavTask create(UavTask task);
    UavTask update(UavTask task);
    void delete(Long id);
    UavTask getById(Long id);
    List<UavTask> getByCreatorId(Long creatorId);
    List<UavTask> getForCommunity(Long creatorId);
    List<UavTask> list(UavTask task);
    Long countByQuery(Long creatorId, String taskName, String taskType, String status, String approvalStatus, String province);
    List<UavTask> pageByQuery(Long creatorId, String taskName, String taskType, String status, String approvalStatus, String province, int offset, int size);
    void updateStatus(Long id, String status);
    void updateProgress(Long id, Integer progress);
}
