package com.csu.cityuavdtcs.controller;

import com.csu.cityuavdtcs.common.Result;
import com.csu.cityuavdtcs.entity.SysOperationLog;
import com.csu.cityuavdtcs.service.SysOperationLogService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/operation-logs")
public class SysOperationLogController {

    private final SysOperationLogService operationLogService;

    public SysOperationLogController(SysOperationLogService operationLogService) {
        this.operationLogService = operationLogService;
    }

    /**
     * 分页查询操作日志（管理员）
     */
    @GetMapping
    public Result<Map<String, Object>> getOperationLogs(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String action,
            @RequestParam(required = false) String module,
            @RequestParam(required = false) String keyword,
            HttpServletRequest request) {
        try {
            // 只查询当前用户的日志(包括管理员)
            Long userId = (Long) request.getAttribute("userId");
            
            int offset = (pageNum - 1) * pageSize;
            var logs = operationLogService.getOperationLogsPage(
                userId, action, module, keyword, offset, pageSize
            );
            int total = operationLogService.countLogs(userId, action, module, keyword);
            
            Map<String, Object> result = new HashMap<>();
            result.put("list", logs);
            result.put("total", total);
            result.put("pageNum", pageNum);
            result.put("pageSize", pageSize);
            
            return Result.success(result);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }
}
