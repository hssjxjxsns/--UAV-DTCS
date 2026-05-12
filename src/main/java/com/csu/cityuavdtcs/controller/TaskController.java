package com.csu.cityuavdtcs.controller;

import com.csu.cityuavdtcs.annotation.OperationLog;
import com.csu.cityuavdtcs.common.Result;
import com.csu.cityuavdtcs.entity.SysUser;
import com.csu.cityuavdtcs.entity.UavTask;
import com.csu.cityuavdtcs.entity.UavAircraft;
import com.csu.cityuavdtcs.mapper.SysUserMapper;
import com.csu.cityuavdtcs.mapper.UavAircraftMapper;
import com.csu.cityuavdtcs.service.ProvinceResolverService;
import com.csu.cityuavdtcs.service.SystemNotificationService;
import com.csu.cityuavdtcs.service.TaskService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/tasks")
public class TaskController {
    private final TaskService taskService;
    private final SysUserMapper sysUserMapper;
    private final SystemNotificationService notificationService;
    private final ProvinceResolverService provinceResolverService;
    private final UavAircraftMapper aircraftMapper;

    public TaskController(TaskService taskService,
                          SysUserMapper sysUserMapper, SystemNotificationService notificationService,
                          ProvinceResolverService provinceResolverService, UavAircraftMapper aircraftMapper) {
        this.taskService = taskService;
        this.sysUserMapper = sysUserMapper;
        this.notificationService = notificationService;
        this.provinceResolverService = provinceResolverService;
        this.aircraftMapper = aircraftMapper;
    }

    @PostMapping
    @OperationLog(action = "CREATE", module = "TASK", description = "创建了任务")
    public Result<UavTask> create(@RequestBody UavTask task, HttpServletRequest request) {
        try {
            Long userId = (Long) request.getAttribute("userId");
            Integer userType = (Integer) request.getAttribute("userType");

            task.setCreatorId(userId);

            // 检查用户是否被禁飞
            SysUser currentUser = sysUserMapper.selectById(userId);
            if (currentUser != null && currentUser.getNoFlyUntil() != null && currentUser.getNoFlyUntil().isAfter(LocalDateTime.now())) {
                return Result.error("您当前处于禁飞状态，禁飞截止时间：" + currentUser.getNoFlyUntil().toString() + "，无法申请飞行计划");
            }

            // 检查所选飞行器是否被禁飞
            if (task.getAircraftId() != null) {
                UavAircraft aircraft = aircraftMapper.selectById(task.getAircraftId());
                if (aircraft != null && aircraft.getNoFlyUntil() != null && aircraft.getNoFlyUntil().isAfter(LocalDateTime.now())) {
                    return Result.error("飞行器【" + aircraft.getAircraftName() + "】已被禁飞，禁飞截止时间：" + aircraft.getNoFlyUntil().toString() + "，无法使用该飞行器");
                }
            }

            if (task.getProvince() == null || task.getProvince().isEmpty()) {
                task.setProvince(provinceResolverService.resolveProvince(task.getAirspaceLng(), task.getAirspaceLat()));
            }
            task.setApprovalStatus("PENDING"); // 默认待审批
            if (userType == 3) {
                task.setApprovalStatus("APPROVED"); // 管理员直接审批通过
            }
            return Result.success(taskService.create(task));
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @PutMapping("/{id}")
    @OperationLog(action = "UPDATE", module = "TASK", description = "更新了任务")
    public Result<UavTask> update(@PathVariable Long id, @RequestBody UavTask task, HttpServletRequest request) {
        try {
            task.setId(id);
            if (task.getProvince() == null || task.getProvince().isEmpty()) {
                task.setProvince(provinceResolverService.resolveProvince(task.getAirspaceLng(), task.getAirspaceLat()));
            }
            task.setApprovalStatus("PENDING"); // 修改后需要重新审批
            return Result.success(taskService.update(task));
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @PutMapping("/{id}/approve")
    @OperationLog(action = "APPROVE", module = "TASK")
    public Result<Void> approve(@PathVariable Long id, @RequestParam String status, @RequestParam(required = false) String remark, HttpServletRequest request) {
        try {
            Long userId = (Long) request.getAttribute("userId");
            Integer userType = (Integer) request.getAttribute("userType");

            // 只有管理员可以审批
            if (userType != 3) {
                return Result.error("无权审批");
            }

            SysUser approver = sysUserMapper.selectById(userId);
            String adminProvince = approver != null ? approver.getProvince() : null;
            if (adminProvince == null || adminProvince.isEmpty()) {
                return Result.error("请先在个人中心设置管辖省份");
            }

            UavTask task = taskService.getById(id);
            if (task == null) {
                return Result.error("任务不存在");
            }

            String resolvedProvince = provinceResolverService.resolveProvince(task.getAirspaceLng(), task.getAirspaceLat());
            if (resolvedProvince != null && (task.getProvince() == null || task.getProvince().isEmpty())) {
                task.setProvince(resolvedProvince);
            }
            String adminNormalized = provinceResolverService.normalizeProvince(adminProvince);
            String taskNormalized = provinceResolverService.normalizeProvince(resolvedProvince != null ? resolvedProvince : task.getProvince());
            if (adminNormalized != null && taskNormalized != null && !adminNormalized.equals(taskNormalized)) {
                return Result.error("无权审批非本省任务");
            }
            if (adminNormalized != null && taskNormalized == null) {
                return Result.error("无法判定任务所属省份");
            }

            task.setApprovalStatus(status);
            task.setApproverId(userId);
            task.setApproveTime(LocalDateTime.now());
            task.setApproveRemark(remark);
            taskService.update(task);

            // 审批完成后发送通知
            SysUser creator = sysUserMapper.selectById(task.getCreatorId());
            String statusText = "APPROVED".equals(status) ? "审批通过" : "审批拒绝";
            String title = "任务审批结果通知";
            String content = String.format("您的任务「%s」已%s%s",
                    task.getTaskName(),
                    statusText,
                    remark != null && !remark.isEmpty() ? "，备注：" + remark : "");
            notificationService.sendToAll(title, content, "URGENT", userId);

            return Result.success();
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @DeleteMapping("/{id}")
    @OperationLog(action = "DELETE", module = "TASK", description = "删除了任务")
    public Result<Void> delete(@PathVariable Long id) {
        try {
            taskService.delete(id);
            return Result.success();
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/{id}")
    public Result<UavTask> getById(@PathVariable Long id) {
        try {
            return Result.success(taskService.getById(id));
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/my/page")
    public Result<Object> getMyPage(@RequestParam(defaultValue = "1") int page,
                                    @RequestParam(defaultValue = "10") int size,
                                    @RequestParam(required = false) String taskName,
                                    @RequestParam(required = false) String taskType,
                                    @RequestParam(required = false) String status,
                                    @RequestParam(required = false) String approvalStatus,
                                    @RequestParam(defaultValue = "false") boolean orderAsc,
                                    HttpServletRequest request) {
        try {
            Long userId = (Long) request.getAttribute("userId");
            UavTask query = new UavTask();
            query.setCreatorId(userId);
            if (taskName != null && !taskName.isEmpty()) {
                query.setTaskName(taskName);
            }
            if (taskType != null && !taskType.isEmpty()) {
                query.setTaskType(taskType);
            }
            if (status != null && !status.isEmpty()) {
                query.setStatus(status);
            }
            if (approvalStatus != null && !approvalStatus.isEmpty()) {
                query.setApprovalStatus(approvalStatus);
            }

            List<UavTask> list = taskService.list(query);
            int total = list.size();

            // 排序
            list.sort((a, b) -> {
                int cmp = 0;
                if (orderAsc) {
                    cmp = a.getCreateTime().compareTo(b.getCreateTime());
                } else {
                    cmp = b.getCreateTime().compareTo(a.getCreateTime());
                }
                return cmp;
            });

            // 分页
            int start = (page - 1) * size;
            int end = Math.min(start + size, total);
            List<UavTask> pageList = start < total ? list.subList(start, end) : new java.util.ArrayList<>();

            Map<String, Object> result = new java.util.HashMap<>();
            result.put("list", pageList);
            result.put("total", total);
            result.put("page", page);
            result.put("size", size);

            return Result.success(result);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/my")
    public Result<List<UavTask>> getMyTasks(HttpServletRequest request) {
        try {
            Long userId = (Long) request.getAttribute("userId");
            UavTask query = new UavTask();
            query.setCreatorId(userId);
            return Result.success(taskService.list(query));
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/my/community")
    public Result<List<UavTask>> getMyCommunityTasks(HttpServletRequest request) {
        try {
            Long userId = (Long) request.getAttribute("userId");
            return Result.success(taskService.getForCommunity(userId));
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/list")
    public Result<List<UavTask>> list(UavTask task, HttpServletRequest request) {
        try {
            Integer userType = (Integer) request.getAttribute("userType");
            Long userId = (Long) request.getAttribute("userId");
            if (userType != 3) {
                task.setCreatorId(userId);
            } else {
                SysUser admin = sysUserMapper.selectById(userId);
                if (admin != null && admin.getProvince() != null && !admin.getProvince().isEmpty()) {
                    task.setProvince(admin.getProvince());
                }
            }
            return Result.success(taskService.list(task));
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/list/page")
    public Result<Object> listPage(@RequestParam(defaultValue = "1") int page,
                                 @RequestParam(defaultValue = "10") int size,
                                 @RequestParam(required = false) String taskName,
                                 @RequestParam(required = false) String taskType,
                                 @RequestParam(required = false) String status,
                                 @RequestParam(required = false) String approvalStatus,
                                 HttpServletRequest request) {
        try {
            Integer userType = (Integer) request.getAttribute("userType");
            Long userId = (Long) request.getAttribute("userId");

            int safePage = Math.max(page, 1);
            int safeSize = Math.min(Math.max(size, 1), 100);
            int offset = (safePage - 1) * safeSize;

            Long creatorId = (userType != 3) ? userId : null;
            String province = null;
            if (userType == 3) {
                SysUser admin = sysUserMapper.selectById(userId);
                province = admin != null ? admin.getProvince() : null;
                if (province == null || province.isEmpty()) {
                    return Result.error("请先在个人中心设置管辖省份");
                }
            }

            Long total = taskService.countByQuery(creatorId, taskName, taskType, status, approvalStatus, province);
            List<UavTask> pageList = taskService.pageByQuery(creatorId, taskName, taskType, status, approvalStatus, province, offset, safeSize);

            Map<String, Object> result = new java.util.HashMap<>();
            result.put("list", pageList);
            result.put("total", total == null ? 0 : total);
            result.put("page", safePage);
            result.put("size", safeSize);

            return Result.success(result);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @PutMapping("/{id}/status")
    public Result<Void> updateStatus(@PathVariable Long id, @RequestParam String status) {
        try {
            taskService.updateStatus(id, status);
            return Result.success();
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @PutMapping("/{id}/progress")
    public Result<Void> updateProgress(@PathVariable Long id, @RequestParam Integer progress) {
        try {
            taskService.updateProgress(id, progress);
            return Result.success();
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }
}
