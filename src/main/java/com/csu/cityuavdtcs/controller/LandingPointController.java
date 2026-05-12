package com.csu.cityuavdtcs.controller;

import com.csu.cityuavdtcs.annotation.OperationLog;
import com.csu.cityuavdtcs.common.Result;
import com.csu.cityuavdtcs.entity.LandingPoint;
import com.csu.cityuavdtcs.entity.TaskNotification;
import com.csu.cityuavdtcs.entity.SysUser;
import com.csu.cityuavdtcs.mapper.SysUserMapper;
import com.csu.cityuavdtcs.service.LandingPointService;
import com.csu.cityuavdtcs.service.NotificationService;
import com.csu.cityuavdtcs.service.ProvinceResolverService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/landing-points")
public class LandingPointController {
    private final LandingPointService pointService;
    private final NotificationService notificationService;
    private final SysUserMapper userMapper;
    private final ProvinceResolverService provinceResolverService;

    public LandingPointController(LandingPointService pointService, NotificationService notificationService, SysUserMapper userMapper, ProvinceResolverService provinceResolverService) {
        this.pointService = pointService;
        this.notificationService = notificationService;
        this.userMapper = userMapper;
        this.provinceResolverService = provinceResolverService;
    }

    @PostMapping
    @OperationLog(action = "CREATE", module = "LANDING_POINT", description = "创建了起降地")
    public Result<LandingPoint> create(@RequestBody LandingPoint point, HttpServletRequest request) {
        try {
            Long userId = (Long) request.getAttribute("userId");
            point.setOperatorId(userId);
            // 根据经纬度自动解析省份
            if (point.getProvince() == null || point.getProvince().isEmpty()) {
                point.setProvince(provinceResolverService.resolveProvince(point.getLongitude(), point.getLatitude()));
            }
            return Result.success(pointService.create(point));
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @PutMapping("/{id}")
    @OperationLog(action = "UPDATE", module = "LANDING_POINT", description = "更新了起降地")
    public Result<LandingPoint> update(@PathVariable Long id, @RequestBody LandingPoint point) {
        try {
            point.setId(id);
            // 更新时如果省份为空，自动解析
            if (point.getProvince() == null || point.getProvince().isEmpty()) {
                point.setProvince(provinceResolverService.resolveProvince(point.getLongitude(), point.getLatitude()));
            }
            return Result.success(pointService.update(point));
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @DeleteMapping("/{id}")
    @OperationLog(action = "DELETE", module = "LANDING_POINT", description = "删除了起降地")
    public Result<Void> delete(@PathVariable Long id) {
        try {
            // 获取要删除的起降点信息
            LandingPoint point = pointService.getById(id);
            if (point != null && point.getOperatorId() != null) {
                // 只删除已通过的用户申请时才通知
                if ("APPROVED".equals(point.getApprovalStatus()) && "USER".equals(point.getSourceType())) {
                    SysUser applicant = userMapper.selectById(point.getOperatorId());
                    if (applicant != null) {
                        TaskNotification notification = new TaskNotification();
                        notification.setUserId(point.getOperatorId());
                        notification.setNotificationType("APPROVAL");
                        notification.setRelatedId(id);
                        notification.setTitle("起降地删除通知");
                        notification.setContent(String.format("您的起降地申请 \"%s\" 已被管理员删除。原因：%s",
                                point.getPointName(),
                                "不符合要求或已过期"));
                        notification.setIsRead(0);
                        notificationService.create(notification);
                    }
                }
            }

            pointService.delete(id);
            return Result.success();
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/{id}")
    public Result<LandingPoint> getById(@PathVariable Long id) {
        try {
            return Result.success(pointService.getById(id));
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/my")
    public Result<List<LandingPoint>> getMyPoints(HttpServletRequest request) {
        try {
            Long userId = (Long) request.getAttribute("userId");
            return Result.success(pointService.getByOperatorId(userId));
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/list")
    public Result<List<LandingPoint>> list(LandingPoint point) {
        try {
            return Result.success(pointService.list(point));
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @PostMapping("/search")
    public Result<List<LandingPoint>> search(@RequestBody LandingPoint point) {
        try {
            // 支持按名称或地址搜索
            LandingPoint searchPoint = new LandingPoint();
            if (point.getPointName() != null && !point.getPointName().isEmpty()) {
                searchPoint.setPointName(point.getPointName());
            }
            if (point.getAddress() != null && !point.getAddress().isEmpty()) {
                searchPoint.setAddress(point.getAddress());
            }
            if (point.getSourceType() != null && !point.getSourceType().isEmpty()) {
                searchPoint.setSourceType(point.getSourceType());
            }
            if (point.getApprovalStatus() != null && !point.getApprovalStatus().isEmpty()) {
                searchPoint.setApprovalStatus(point.getApprovalStatus());
            }
            if (point.getStatus() != null) {
                searchPoint.setStatus(point.getStatus());
            }
            if (point.getOperatorId() != null) {
                searchPoint.setOperatorId(point.getOperatorId());
            }
            
            return Result.success(pointService.search(searchPoint));
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/enabled")
    public Result<List<LandingPoint>> getEnabled() {
        try {
            return Result.success(pointService.getEnabled());
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    // 审批起降地申请
    @PutMapping("/{id}/approve")
    @OperationLog(action = "APPROVE", module = "LANDING_POINT")
    public Result<LandingPoint> approve(@PathVariable Long id,
                                @RequestBody(required = false) Map<String, String> params,
                                HttpServletRequest request) {
        try {
            String status = params != null ? params.get("status") : null;
            String remark = params != null ? params.get("remark") : null;

            Long userId = (Long) request.getAttribute("userId");
            Integer userType = (Integer) request.getAttribute("userType");

            // 只有管理员可以审批
            if (userType != 3) {
                return Result.error("无权审批");
            }

            SysUser admin = userMapper.selectById(userId);
            String adminProvince = admin != null ? admin.getProvince() : null;
            if (adminProvince == null || adminProvince.isEmpty()) {
                return Result.error("请先在个人中心设置管辖省份");
            }

            LandingPoint existing = pointService.getById(id);
            if (existing == null) {
                return Result.error("起降地不存在");
            }

            String resolvedProvince = provinceResolverService.resolveProvince(existing.getLongitude(), existing.getLatitude());
            String adminNormalized = provinceResolverService.normalizeProvince(adminProvince);
            String pointNormalized = provinceResolverService.normalizeProvince(resolvedProvince != null ? resolvedProvince : existing.getProvince());
            if (adminNormalized != null && pointNormalized != null && !adminNormalized.equals(pointNormalized)) {
                return Result.error("无权审批非本省起降点");
            }
            if (adminNormalized != null && pointNormalized == null) {
                return Result.error("无法判定起降点所属省份");
            }

            LandingPoint point = pointService.approve(id, status, remark, userId);

            // 发送通知给申请人
            if (point != null && point.getOperatorId() != null) {
                SysUser applicant = userMapper.selectById(point.getOperatorId());
                if (applicant != null) {
                    TaskNotification notification = new TaskNotification();
                    notification.setUserId(point.getOperatorId());
                    notification.setNotificationType("APPROVAL");
                    notification.setRelatedId(id);
                    notification.setTitle("起降地审批结果通知");
                    notification.setContent(String.format("您的起降地申请 \"%s\" 已被%s。备注：%s",
                            point.getPointName(),
                            "APPROVED".equals(status) ? "批准" : "拒绝",
                            remark != null ? remark : "无"));
                    notification.setIsRead(0);
                    notificationService.create(notification);
                }
            }

            return Result.success(point);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    // 获取待审批的列表
    @GetMapping("/pending")
    public Result<List<LandingPoint>> getPending(HttpServletRequest request) {
        try {
            Integer userType = (Integer) request.getAttribute("userType");
            Long userId = (Long) request.getAttribute("userId");
            
            // 只有管理员可以查看待审批列表
            if (userType != 3) {
                return Result.error("无权访问");
            }

            SysUser admin = userMapper.selectById(userId);
            String adminProvince = admin != null ? admin.getProvince() : null;
            if (adminProvince == null || adminProvince.isEmpty()) {
                return Result.error("请先在个人中心设置管辖省份");
            }

            String adminNormalized = provinceResolverService.normalizeProvince(adminProvince);
            List<LandingPoint> list = pointService.getPending();
            if (adminNormalized != null) {
                list = list.stream().filter(point -> {
                    String resolved = point.getProvince();
                    if (resolved == null || resolved.isEmpty()) {
                        resolved = provinceResolverService.resolveProvince(point.getLongitude(), point.getLatitude());
                    }
                    String normalized = provinceResolverService.normalizeProvince(resolved);
                    return normalized != null && normalized.equals(adminNormalized);
                }).toList();
            }

            return Result.success(list);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }
}
