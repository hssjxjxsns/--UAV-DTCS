package com.csu.cityuavdtcs.controller;

import com.csu.cityuavdtcs.annotation.OperationLog;
import com.csu.cityuavdtcs.common.Result;
import com.csu.cityuavdtcs.entity.SystemNotification;
import com.csu.cityuavdtcs.entity.SysUser;
import com.csu.cityuavdtcs.entity.UserNotificationRead;
import com.csu.cityuavdtcs.mapper.SysUserMapper;
import com.csu.cityuavdtcs.mapper.UavAircraftMapper;
import com.csu.cityuavdtcs.service.SystemNotificationService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api")
public class SystemNotificationController {

    private final SystemNotificationService notificationService;
    private final SysUserMapper sysUserMapper;
    private final UavAircraftMapper uavAircraftMapper;

    public SystemNotificationController(SystemNotificationService notificationService,
                                         SysUserMapper sysUserMapper,
                                         UavAircraftMapper uavAircraftMapper) {
        this.notificationService = notificationService;
        this.sysUserMapper = sysUserMapper;
        this.uavAircraftMapper = uavAircraftMapper;
    }

    // ==================== 管理员接口 ====================

    /**
     * 创建系统通知
     */
    @PostMapping("/admin/system-notification")
    @OperationLog(action = "CREATE", module = "NOTIFICATION", description = "创建了系统通知")
    public Result<SystemNotification> createNotification(@RequestBody SystemNotification notification) {
        try {
            return Result.success(notificationService.create(notification));
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 更新系统通知
     */
    @PutMapping("/admin/system-notification/{id}")
    @OperationLog(action = "UPDATE", module = "NOTIFICATION", description = "更新了系统通知")
    public Result<SystemNotification> updateNotification(@PathVariable Long id, @RequestBody SystemNotification notification) {
        try {
            notification.setId(id);
            return Result.success(notificationService.update(notification));
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 删除系统通知
     */
    @DeleteMapping("/admin/system-notification/{id}")
    @OperationLog(action = "DELETE", module = "NOTIFICATION", description = "删除了系统通知")
    public Result<Void> deleteNotification(@PathVariable Long id) {
        try {
            notificationService.delete(id);
            return Result.success();
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 获取通知列表（管理员）
     */
    @GetMapping("/admin/system-notification/list")
    public Result<List<SystemNotification>> listNotifications(SystemNotification notification) {
        try {
            List<SystemNotification> list = notificationService.list(notification);
            // 为PERSONAL类型通知填充目标用户名
            for (SystemNotification n : list) {
                if ("PERSONAL".equals(n.getTargetType()) && n.getTargetUserId() != null) {
                    SysUser user = sysUserMapper.selectById(n.getTargetUserId());
                    if (user != null) {
                        n.setTargetUserName(user.getRealName() != null && !user.getRealName().isEmpty()
                                ? user.getRealName() + "（" + user.getUsername() + "）"
                                : user.getUsername());
                    }
                }
            }
            return Result.success(list);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 搜索通知发送目标用户（支持用户名/手机号/飞行器编号）
     */
    @GetMapping("/admin/system-notification/search-targets")
    public Result<List<Map<String, Object>>> searchTargets(@RequestParam(required = false) String keyword) {
        try {
            List<SysUser> users = sysUserMapper.searchByKeywordWithAircraft(keyword);
            List<Map<String, Object>> result = new ArrayList<>();
            for (SysUser user : users) {
                Map<String, Object> item = new HashMap<>();
                item.put("id", user.getId());
                item.put("username", user.getUsername());
                item.put("realName", user.getRealName());
                item.put("phone", user.getPhone());
                item.put("userType", user.getUserType());
                // 获取该用户的飞行器编号列表
                List<String> aircraftNos = uavAircraftMapper.selectByOwnerId(user.getId())
                        .stream()
                        .map(a -> a.getAircraftNo())
                        .filter(no -> no != null && !no.isEmpty())
                        .collect(Collectors.toList());
                item.put("aircraftNos", aircraftNos);
                // 构建显示标签
                String label = (user.getRealName() != null && !user.getRealName().isEmpty())
                        ? user.getRealName() + "（" + user.getUsername() + "）"
                        : user.getUsername();
                if (!aircraftNos.isEmpty()) {
                    label += " [" + String.join(", ", aircraftNos) + "]";
                }
                item.put("label", label);
                result.add(item);
            }
            return Result.success(result);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    // ==================== 用户接口 ====================

    /**
     * 获取当前用户的系统通知
     */
    @GetMapping("/system-notifications/my")
    public Result<List<SystemNotification>> getMyNotifications(HttpServletRequest request) {
        try {
            Long userId = (Long) request.getAttribute("userId");
            return Result.success(notificationService.getActiveForUser(userId));
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 获取未读通知数量
     */
    @GetMapping("/system-notifications/unread/count")
    public Result<Integer> getUnreadCount(HttpServletRequest request) {
        try {
            Long userId = (Long) request.getAttribute("userId");
            List<UserNotificationRead> unreadList = notificationService.getUnreadByUserId(userId);
            return Result.success(unreadList.size());
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 标记通知为已读
     */
    @PutMapping("/system-notifications/{id}/read")
    public Result<Void> markAsRead(@PathVariable Long id, HttpServletRequest request) {
        try {
            Long userId = (Long) request.getAttribute("userId");
            notificationService.markAsRead(id, userId);
            return Result.success();
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 全部标记为已读
     */
    @PutMapping("/system-notifications/read-all")
    public Result<Void> markAllAsRead(HttpServletRequest request) {
        try {
            Long userId = (Long) request.getAttribute("userId");
            notificationService.markAllAsRead(userId);
            return Result.success();
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    // ==================== 监控页面专用接口 ====================

    /**
     * 获取指定飞行器的通知列表（监控页面专用）
     */
    @GetMapping("/admin/notifications/aircraft/{aircraftId}")
    public Result<List<SystemNotification>> getAircraftNotifications(@PathVariable Long aircraftId) {
        try {
            List<SystemNotification> notifications = notificationService.getNotificationsByAircraftId(aircraftId);
            return Result.success(notifications);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 向指定飞行器发送通知（监控页面专用）
     */
    @PostMapping("/admin/notifications/aircraft/{aircraftId}")
    public Result<Void> sendToAircraft(
            @PathVariable Long aircraftId,
            @RequestBody SystemNotification notification,
            HttpServletRequest request) {
        try {
            Integer userType = (Integer) request.getAttribute("userType");
            Long userId = (Long) request.getAttribute("userId");

            // 只有管理员才能发送通知
            if (userType != 3) {
                return Result.error("无权发送通知");
            }

            notification.setTargetType("AIRCRAFT");
            notification.setTargetAircraftId(aircraftId);
            notification.setPublishedBy(userId);
            notificationService.create(notification);
            return Result.success();
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }
}
