package com.csu.cityuavdtcs.service.impl;

import com.csu.cityuavdtcs.entity.SysOperationLog;
import com.csu.cityuavdtcs.mapper.SysOperationLogMapper;
import com.csu.cityuavdtcs.service.SysOperationLogService;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class SysOperationLogServiceImpl implements SysOperationLogService {

    private final SysOperationLogMapper mapper;

    public SysOperationLogServiceImpl(SysOperationLogMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public void log(Long userId, String username, String action, String module, String description, Long targetId, String targetType) {
        SysOperationLog log = new SysOperationLog();
        log.setUserId(userId);
        log.setUsername(username);
        log.setAction(action);
        log.setModule(module);
        log.setDescription(description);
        log.setTargetId(targetId);
        log.setTargetType(targetType);
        log.setCreateTime(LocalDateTime.now());
        mapper.insert(log);
    }

    @Override
    public List<SysOperationLog> getOperationLogsPage(Long userId, String action, String module, String keyword, int offset, int limit) {
        return mapper.selectPage(userId, action, module, keyword, offset, limit);
    }

    @Override
    public int countLogs(Long userId, String action, String module, String keyword) {
        return mapper.countLogs(userId, action, module, keyword);
    }
}
