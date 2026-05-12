package com.csu.cityuavdtcs.service.impl;

import com.csu.cityuavdtcs.entity.SysUser;
import com.csu.cityuavdtcs.entity.UavTask;
import com.csu.cityuavdtcs.mapper.SysUserMapper;
import com.csu.cityuavdtcs.mapper.UavTaskMapper;
import com.csu.cityuavdtcs.service.TaskService;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Random;

@Service
public class TaskServiceImpl implements TaskService {
    private final UavTaskMapper taskMapper;
    private final SysUserMapper userMapper;

    public TaskServiceImpl(UavTaskMapper taskMapper, SysUserMapper userMapper) {
        this.taskMapper = taskMapper;
        this.userMapper = userMapper;
    }

    private String getUsernameById(Long userId) {
        if (userId == null) return "未知用户";
        SysUser user = userMapper.selectById(userId);
        return user != null ? user.getUsername() : "未知用户";
    }

    @Override
    public UavTask create(UavTask task) {
        if (task.getTaskNo() == null || task.getTaskNo().isEmpty()) {
            task.setTaskNo("TASK" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss")) + String.format("%03d", new Random().nextInt(1000)));
        }
        task.setStatus("PENDING");
        task.setProgress(0);
        taskMapper.insert(task);
        return task;
    }

    @Override
    public UavTask update(UavTask task) {
        taskMapper.updateById(task);
        return taskMapper.selectById(task.getId());
    }

    @Override
    public void delete(Long id) {
        UavTask task = taskMapper.selectById(id);
        taskMapper.deleteById(id);
    }

    @Override
    public UavTask getById(Long id) {
        return taskMapper.selectById(id);
    }

    @Override
    public List<UavTask> getByCreatorId(Long creatorId) {
        return taskMapper.selectByCreatorId(creatorId);
    }

    @Override
    public List<UavTask> getForCommunity(Long creatorId) {
        return taskMapper.selectForCommunity(creatorId);
    }

    @Override
    public List<UavTask> list(UavTask task) {
        return taskMapper.selectList(task);
    }

    @Override
    public Long countByQuery(Long creatorId, String taskName, String taskType, String status, String approvalStatus, String province) {
        return taskMapper.countByQuery(creatorId, taskName, taskType, status, approvalStatus, province);
    }

    @Override
    public List<UavTask> pageByQuery(Long creatorId, String taskName, String taskType, String status, String approvalStatus, String province, int offset, int size) {
        return taskMapper.selectPageByQuery(creatorId, taskName, taskType, status, approvalStatus, province, offset, size);
    }

    @Override
    public void updateStatus(Long id, String status) {
        taskMapper.updateStatusById(id, status);
    }

    @Override
    public void updateProgress(Long id, Integer progress) {
        taskMapper.updateProgressById(id, progress);
    }
}
