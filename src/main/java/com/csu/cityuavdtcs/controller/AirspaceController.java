package com.csu.cityuavdtcs.controller;

import com.csu.cityuavdtcs.annotation.OperationLog;
import com.csu.cityuavdtcs.common.Result;
import com.csu.cityuavdtcs.entity.Airspace;
import com.csu.cityuavdtcs.service.AirspaceService;
import com.csu.cityuavdtcs.service.SystemNotificationService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/airspace")
public class AirspaceController {
    private final AirspaceService airspaceService;
    private final SystemNotificationService notificationService;

    public AirspaceController(AirspaceService airspaceService, SystemNotificationService notificationService) {
        this.airspaceService = airspaceService;
        this.notificationService = notificationService;
    }

    @PostMapping
    @OperationLog(action = "CREATE", module = "AIRSPACE", description = "创建了空域")
    public Result<Airspace> create(@RequestBody Airspace airspace, HttpServletRequest request) {
        try {
            Airspace result = airspaceService.create(airspace);

            // 空域发布时发送通知
            Long userId = (Long) request.getAttribute("userId");
            String title = "新空域发布通知";
            String content = String.format("新空域「%s」已发布，类型：%s，高度范围：%d-%d米",
                    airspace.getAirspaceName(),
                    getAirspaceTypeName(airspace.getAirspaceType()),
                    airspace.getMinAltitude(),
                    airspace.getMaxAltitude());
            notificationService.sendToAll(title, content, "URGENT", userId);

            return Result.success(result);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @PutMapping("/{id}")
    @OperationLog(action = "UPDATE", module = "AIRSPACE", description = "更新了空域")
    public Result<Airspace> update(@PathVariable Long id, @RequestBody Airspace airspace) {
        try {
            airspace.setId(id);
            
            // 确保几何数据不为空字符串，而是设为null
            if (airspace.getShapeType() != null) {
                if ("POLYGON".equals(airspace.getShapeType()) && 
                    (airspace.getBoundaryPolygon() == null || airspace.getBoundaryPolygon().isEmpty())) {
                    return Result.error("多边形空域必须提供边界数据");
                }
                if ("CIRCLE".equals(airspace.getShapeType()) && 
                    (airspace.getCircleCenter() == null || airspace.getCircleCenter().isEmpty() || 
                     airspace.getCircleRadius() == null || airspace.getCircleRadius() <= 0)) {
                    return Result.error("圆形空域必须提供圆心和半径");
                }
            }
            
            return Result.success(airspaceService.update(airspace));
        } catch (Exception e) {
            e.printStackTrace();
            return Result.error(e.getMessage());
        }
    }

    @PutMapping("/{id}/status")
    public Result<Void> updateStatus(@PathVariable Long id, @RequestParam Integer status) {
        try {
            airspaceService.updateStatus(id, status);
            return Result.success();
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @DeleteMapping("/{id}")
    @OperationLog(action = "DELETE", module = "AIRSPACE", description = "删除了空域")
    public Result<Void> delete(@PathVariable Long id) {
        try {
            airspaceService.delete(id);
            return Result.success();
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/{id}")
    public Result<Airspace> getById(@PathVariable Long id) {
        try {
            return Result.success(airspaceService.getById(id));
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/list")
    public Result<List<Airspace>> list(Airspace airspace) {
        try {
            List<Airspace> result = airspaceService.list(airspace);
            System.out.println("[AirspaceController.list] 查询空域列表, 条件: " + airspace + ", 返回数量: " + result.size());
            return Result.success(result);
        } catch (Exception e) {
            e.printStackTrace();
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/list/page")
    public Result<Object> listPage(@RequestParam(defaultValue = "1") int page,
                                   @RequestParam(defaultValue = "10") int size,
                                   @RequestParam(required = false) String name,
                                   @RequestParam(required = false) String type,
                                   @RequestParam(required = false) Integer status) {
        try {
            int safePage = Math.max(page, 1);
            int safeSize = Math.min(Math.max(size, 1), 100);
            int offset = (safePage - 1) * safeSize;

            Long total = airspaceService.countByQuery(name, type, status);
            List<Airspace> pageList = airspaceService.pageByQuery(name, type, status, offset, safeSize);

            java.util.Map<String, Object> result = new java.util.HashMap<>();
            result.put("list", pageList);
            result.put("total", total == null ? 0 : total);
            result.put("page", safePage);
            result.put("size", safeSize);

            return Result.success(result);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/enabled")
    public Result<List<Airspace>> getEnabled() {
        try {
            return Result.success(airspaceService.getEnabled());
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    private String getAirspaceTypeName(String type) {
        if (type == null) return "未知";
        switch (type) {
            case "CONTROLLED": return "管制区";
            case "RESTRICTED": return "限制区";
            case "PROHIBITED": return "禁飞区";
            case "OPEN": return "开放区";
            default: return type;
        }
    }
}
