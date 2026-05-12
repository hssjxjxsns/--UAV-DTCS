package com.csu.cityuavdtcs.controller;

import com.csu.cityuavdtcs.annotation.OperationLog;
import com.csu.cityuavdtcs.common.Result;
import com.csu.cityuavdtcs.entity.UavAutoWarning;
import com.csu.cityuavdtcs.service.UavAutoWarningService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/auto-warnings")
public class UavAutoWarningController {

    private final UavAutoWarningService warningService;

    public UavAutoWarningController(UavAutoWarningService warningService) {
        this.warningService = warningService;
    }

    /**
     * 获取活跃预警列表
     */
    @GetMapping("/active")
    public Result<List<UavAutoWarning>> getActiveList(HttpServletRequest request) {
        try {
            Integer userType = (Integer) request.getAttribute("userType");
            if (userType != 3) {
                return Result.error("无权访问");
            }
            return Result.success(warningService.getActiveList());
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 按状态查询
     */
    @GetMapping("/by-status")
    public Result<List<UavAutoWarning>> getByStatus(
            @RequestParam String status,
            HttpServletRequest request) {
        try {
            Integer userType = (Integer) request.getAttribute("userType");
            if (userType != 3) {
                return Result.error("无权访问");
            }
            return Result.success(warningService.getByStatus(status));
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 按预警类型查询
     */
    @GetMapping("/by-type")
    public Result<List<UavAutoWarning>> getByType(
            @RequestParam String type,
            HttpServletRequest request) {
        try {
            Integer userType = (Integer) request.getAttribute("userType");
            if (userType != 3) {
                return Result.error("无权访问");
            }
            return Result.success(warningService.getByWarningType(type));
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 获取预警详情
     */
    @GetMapping("/{id}")
    public Result<UavAutoWarning> getById(@PathVariable Long id, HttpServletRequest request) {
        try {
            Integer userType = (Integer) request.getAttribute("userType");
            if (userType != 3) {
                return Result.error("无权访问");
            }
            return Result.success(warningService.getById(id));
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 处理预警
     */
    @PostMapping("/{id}/handle")
    @OperationLog(action = "UPDATE", module = "AUTO_WARNING", description = "处理了自动预警")
    public Result<Void> handle(
            @PathVariable Long id,
            @RequestParam String status,
            @RequestParam(required = false) String remark,
            HttpServletRequest request) {
        try {
            Integer userType = (Integer) request.getAttribute("userType");
            if (userType != 3) {
                return Result.error("无权访问");
            }
            Long userId = (Long) request.getAttribute("userId");
            warningService.handle(id, userId, status, remark);
            return Result.success();
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 获取预警统计信息
     */
    @GetMapping("/statistics")
    public Result<Map<String, Object>> getStatistics(HttpServletRequest request) {
        try {
            Integer userType = (Integer) request.getAttribute("userType");
            if (userType != 3) {
                return Result.error("无权访问");
            }
            return Result.success(warningService.getStatistics());
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 分页查询预警列表
     */
    @GetMapping("/list")
    public Result<Map<String, Object>> listPage(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String warningType,
            @RequestParam(required = false) String warningLevel,
            @RequestParam(required = false) String status,
            HttpServletRequest request) {
        try {
            Integer userType = (Integer) request.getAttribute("userType");
            if (userType != 3) {
                return Result.error("无权访问");
            }
            return Result.success(warningService.listPage(page, size, warningType, warningLevel, status));
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }
}
