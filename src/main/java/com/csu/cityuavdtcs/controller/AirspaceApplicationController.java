package com.csu.cityuavdtcs.controller;

import com.csu.cityuavdtcs.annotation.OperationLog;
import com.csu.cityuavdtcs.common.Result;
import com.csu.cityuavdtcs.entity.AirspaceApplication;
import com.csu.cityuavdtcs.service.AirspaceApplicationService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/airspace-applications")
public class AirspaceApplicationController {
    private final AirspaceApplicationService applicationService;

    public AirspaceApplicationController(AirspaceApplicationService applicationService) {
        this.applicationService = applicationService;
    }

    @PostMapping
    @OperationLog(action = "CREATE", module = "AIRSPACE_APPLICATION", description = "提交了空域申请")
    public Result<AirspaceApplication> create(@RequestBody AirspaceApplication application, HttpServletRequest request) {
        try {
            Long userId = (Long) request.getAttribute("userId");
            application.setApplicantId(userId);
            return Result.success(applicationService.create(application));
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @PutMapping("/{id}")
    @OperationLog(action = "UPDATE", module = "AIRSPACE_APPLICATION", description = "更新了空域申请")
    public Result<AirspaceApplication> update(@PathVariable Long id, @RequestBody AirspaceApplication application, HttpServletRequest request) {
        try {
            application.setId(id);
            return Result.success(applicationService.update(application));
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @DeleteMapping("/{id}")
    @OperationLog(action = "DELETE", module = "AIRSPACE_APPLICATION", description = "删除了空域申请")
    public Result<Void> delete(@PathVariable Long id) {
        try {
            applicationService.delete(id);
            return Result.success();
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/{id}")
    public Result<AirspaceApplication> getById(@PathVariable Long id) {
        try {
            return Result.success(applicationService.getById(id));
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/my")
    public Result<List<AirspaceApplication>> getMyApplications(HttpServletRequest request) {
        try {
            Long userId = (Long) request.getAttribute("userId");
            return Result.success(applicationService.getByApplicantId(userId));
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/pending")
    public Result<List<AirspaceApplication>> getPending() {
        try {
            return Result.success(applicationService.getPendingApplications());
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/list")
    public Result<List<AirspaceApplication>> list(AirspaceApplication application) {
        try {
            return Result.success(applicationService.list(application));
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/list/page")
    public Result<Object> listPage(@RequestParam(defaultValue = "1") int page,
                                   @RequestParam(defaultValue = "10") int size,
                                   @RequestParam(required = false) String status,
                                   @RequestParam(required = false) String type,
                                   HttpServletRequest request) {
        try {
            Integer userType = (Integer) request.getAttribute("userType");
            Long userId = (Long) request.getAttribute("userId");

            int safePage = Math.max(page, 1);
            int safeSize = Math.min(Math.max(size, 1), 100);
            int offset = (safePage - 1) * safeSize;

            Long applicantId = (userType != 3) ? userId : null;

            Long total = applicationService.countByQuery(applicantId, status, type);
            List<AirspaceApplication> pageList = applicationService.pageByQuery(applicantId, status, type, offset, safeSize);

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

    @PostMapping("/{id}/approve")
    @OperationLog(action = "APPROVE", module = "AIRSPACE_APPLICATION")
    public Result<Void> approve(@PathVariable Long id,
                                @RequestParam(required = false) Long approverId,
                                @RequestParam String status,
                                @RequestParam(required = false) String remark,
                                HttpServletRequest request) {
        try {
            Integer userType = (Integer) request.getAttribute("userType");
            Long userId = (Long) request.getAttribute("userId");
            if (userType == null || userType != 3) {
                return Result.error("无权审批");
            }
            Long finalApproverId = approverId != null ? approverId : userId;
            applicationService.approve(id, finalApproverId, status, remark);
            return Result.success();
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }
}
