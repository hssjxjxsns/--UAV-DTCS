package com.csu.cityuavdtcs.controller;

import com.csu.cityuavdtcs.common.Result;
import com.csu.cityuavdtcs.entity.StatisticsData;
import com.csu.cityuavdtcs.service.StatisticsService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/statistics")
public class StatisticsController {
    private final StatisticsService statisticsService;

    public StatisticsController(StatisticsService statisticsService) {
        this.statisticsService = statisticsService;
    }

    @PostMapping
    public Result<StatisticsData> save(@RequestBody StatisticsData data) {
        try {
            return Result.success(statisticsService.save(data));
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/user")
    public Result<List<StatisticsData>> getByUser(HttpServletRequest request) {
        try {
            Long userId = (Long) request.getAttribute("userId");
            return Result.success(statisticsService.getByUserId(userId));
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/enterprise")
    public Result<List<StatisticsData>> getByEnterprise(HttpServletRequest request) {
        try {
            Long userId = (Long) request.getAttribute("userId");
            return Result.success(statisticsService.getByEnterpriseId(userId));
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/range")
    public Result<List<StatisticsData>> getByDateRange(@RequestParam LocalDate startDate, @RequestParam LocalDate endDate) {
        try {
            return Result.success(statisticsService.getByDateRange(startDate, endDate));
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/dashboard")
    public Result<Map<String, Object>> getDashboard(HttpServletRequest request) {
        try {
            Long userId = (Long) request.getAttribute("userId");
            Integer userType = (Integer) request.getAttribute("userType");
            return Result.success(statisticsService.getDashboardData(userId, userType));
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/task-type")
    public Result<List<Map<String, Object>>> getTaskTypeStatistics(@RequestParam(defaultValue = "day") String period) {
        try {
            return Result.success(statisticsService.getTaskTypeStatistics(period));
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/monitor")
    public Result<Map<String, Object>> getMonitorStatistics() {
        try {
            return Result.success(statisticsService.getMonitorStatistics());
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/today")
    public Result<Map<String, Object>> getTodayStatistics() {
        try {
            return Result.success(statisticsService.getTodayStatistics());
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/airspace")
    public Result<List<Map<String, Object>>> getAirspaceStatistics() {
        try {
            return Result.success(statisticsService.getAirspaceStatistics());
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/task-status")
    public Result<Map<String, Object>> getTaskStatusStatistics(@RequestParam(defaultValue = "day") String period) {
        try {
            return Result.success(statisticsService.getTaskStatusStatistics(period));
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/overview")
    public Result<Map<String, Object>> getOverviewStatistics() {
        try {
            return Result.success(statisticsService.getOverviewStatistics());
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/export")
    public void exportStatistics(HttpServletResponse response,
                                 @RequestParam String format,
                                 @RequestParam String dataTypes,
                                 @RequestParam(required = false) String startDate,
                                 @RequestParam(required = false) String endDate) {
        try {
            statisticsService.exportStatistics(response, format, dataTypes, startDate, endDate);
        } catch (Exception e) {
            e.printStackTrace();
            try {
                response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
                response.setContentType("application/json;charset=UTF-8");
                response.getWriter().write("{\"code\":500,\"message\":\"导出失败: " + e.getMessage() + "\"}");
            } catch (Exception ex) {
                ex.printStackTrace();
            }
        }
    }

    @GetMapping("/export/preview")
    public Result<Map<String, Object>> getExportPreview(@RequestParam String dataTypes,
                                                       @RequestParam(required = false) String startDate,
                                                       @RequestParam(required = false) String endDate) {
        try {
            return Result.success(statisticsService.getExportPreview(dataTypes, startDate, endDate));
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/export/selected")
    public void exportSelectedStatistics(HttpServletResponse response,
                                        @RequestParam String format,
                                        @RequestParam String dataTypes,
                                        @RequestParam String selectedIds) {
        try {
            statisticsService.exportSelectedStatistics(response, format, dataTypes, selectedIds);
        } catch (Exception e) {
            e.printStackTrace();
            try {
                response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
                response.setContentType("application/json;charset=UTF-8");
                response.getWriter().write("{\"code\":500,\"message\":\"导出失败: " + e.getMessage() + "\"}");
            } catch (Exception ex) {
                ex.printStackTrace();
            }
        }
    }
}
