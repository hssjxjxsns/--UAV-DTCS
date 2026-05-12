package com.csu.cityuavdtcs.service;

import com.csu.cityuavdtcs.entity.SysOperationLog;

import java.util.List;

public interface SysOperationLogService {
    void log(Long userId, String username, String action, String module, String description, Long targetId, String targetType);
    
    /**
     * 分页查询操作日志
     */
    List<SysOperationLog> getOperationLogsPage(Long userId, String action, String module, String keyword, int offset, int limit);
    
    /**
     * 统计日志数量
     */
    int countLogs(Long userId, String action, String module, String keyword);
}
