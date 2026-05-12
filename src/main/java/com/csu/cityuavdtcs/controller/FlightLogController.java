package com.csu.cityuavdtcs.controller;

import com.csu.cityuavdtcs.annotation.OperationLog;
import com.csu.cityuavdtcs.common.Result;
import com.csu.cityuavdtcs.dto.FlightLogDetailDTO;
import com.csu.cityuavdtcs.entity.FlightLog;
import com.csu.cityuavdtcs.service.FlightLogService;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/flight-logs")
public class FlightLogController {
    private final FlightLogService logService;

    public FlightLogController(FlightLogService logService) {
        this.logService = logService;
    }

    @PostMapping
    @OperationLog(action = "CREATE", module = "FLIGHT_LOG", description = "创建了飞行日志")
    public Result<FlightLog> create(@RequestBody FlightLog log) {
        try {
            return Result.success(logService.create(log));
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/{id}")
    public Result<FlightLog> getById(@PathVariable Long id) {
        try {
            return Result.success(logService.getById(id));
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/task/{taskId}")
    public Result<List<FlightLog>> getByTaskId(@PathVariable Long taskId) {
        try {
            return Result.success(logService.getByTaskId(taskId));
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/aircraft/{aircraftId}")
    public Result<List<FlightLog>> getByAircraftId(@PathVariable Long aircraftId) {
        try {
            return Result.success(logService.getByAircraftId(aircraftId));
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/pilot/{pilotId}")
    public Result<List<FlightLog>> getByPilotId(@PathVariable Long pilotId) {
        try {
            return Result.success(logService.getByPilotId(pilotId));
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/list")
    public Result<Object> list(@RequestParam(required = false) Integer page,
                               @RequestParam(required = false) Integer size,
                               @RequestParam(required = false) String startDate,
                               @RequestParam(required = false) String endDate,
                               @RequestParam(required = false) String keyword) {
        try {
            if (page != null || size != null) {
                int p = page == null ? 1 : page;
                int s = size == null ? 10 : size;
                Map<String, Object> result = logService.getDetailPage(p, s, startDate, endDate, keyword);
                return Result.success(result);
            }
            return Result.success(logService.getDetailList(startDate, endDate, keyword));
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/export")
    public void export(HttpServletResponse response,
                      @RequestParam(required = false) String startDate,
                      @RequestParam(required = false) String endDate,
                      @RequestParam(required = false) String ids) {
        try {
            if (ids != null && !ids.isEmpty()) {
                // 导出选中的记录
                logService.exportSelectedToExcel(response, ids);
            } else {
                // 导出时间范围内的记录
                logService.exportToExcel(response, startDate, endDate);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
