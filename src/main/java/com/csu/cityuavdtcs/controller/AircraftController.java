package com.csu.cityuavdtcs.controller;

import com.csu.cityuavdtcs.annotation.OperationLog;
import com.csu.cityuavdtcs.common.Result;
import com.csu.cityuavdtcs.entity.AircraftRealtimePosition;
import com.csu.cityuavdtcs.entity.UavAircraft;
import com.csu.cityuavdtcs.entity.SysUser;
import com.csu.cityuavdtcs.entity.UavTask;
import com.csu.cityuavdtcs.entity.LandingPoint;
import com.csu.cityuavdtcs.entity.AirspaceApplication;
import com.csu.cityuavdtcs.mapper.SysUserMapper;
import com.csu.cityuavdtcs.mapper.UavTaskMapper;
import com.csu.cityuavdtcs.service.AircraftRealtimePositionService;
import com.csu.cityuavdtcs.service.AircraftService;
import com.csu.cityuavdtcs.service.ProvinceResolverService;
import com.csu.cityuavdtcs.service.LandingPointService;
import com.csu.cityuavdtcs.service.AirspaceApplicationService;
import com.csu.cityuavdtcs.entity.UavViolationRecord;
import com.csu.cityuavdtcs.entity.ViolationPenaltyNotice;
import com.csu.cityuavdtcs.entity.SystemNotification;
import com.csu.cityuavdtcs.mapper.UavAircraftMapper;
import com.csu.cityuavdtcs.mapper.UavViolationRecordMapper;
import com.csu.cityuavdtcs.mapper.ViolationPenaltyNoticeMapper;
import com.csu.cityuavdtcs.service.SystemNotificationService;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import com.csu.cityuavdtcs.utils.LocalStorageUtil;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("/api/aircraft")
public class AircraftController {
    private static final Logger log = LoggerFactory.getLogger(AircraftController.class);

    @Value("${upload.access-url-base:}")
    private String uploadAccessUrlBase;

    private final AircraftService aircraftService;
    private final SysUserMapper sysUserMapper;
    private final ProvinceResolverService provinceResolverService;
    private final LocalStorageUtil localStorageUtil;
    private final UavTaskMapper taskMapper;
    private final AircraftRealtimePositionService realtimePositionService;
    private final LandingPointService landingPointService;
    private final AirspaceApplicationService airspaceApplicationService;
    private final UavViolationRecordMapper violationRecordMapper;
    private final ViolationPenaltyNoticeMapper violationPenaltyNoticeMapper;
    private final UavAircraftMapper aircraftMapper;
    private final SystemNotificationService notificationService;

    @Autowired
    public AircraftController(AircraftService aircraftService, SysUserMapper sysUserMapper, ProvinceResolverService provinceResolverService, LocalStorageUtil localStorageUtil, UavTaskMapper taskMapper, AircraftRealtimePositionService realtimePositionService, LandingPointService landingPointService, AirspaceApplicationService airspaceApplicationService, UavViolationRecordMapper violationRecordMapper, ViolationPenaltyNoticeMapper violationPenaltyNoticeMapper, UavAircraftMapper aircraftMapper, SystemNotificationService notificationService) {
        this.aircraftService = aircraftService;
        this.sysUserMapper = sysUserMapper;
        this.provinceResolverService = provinceResolverService;
        this.localStorageUtil = localStorageUtil;
        this.taskMapper = taskMapper;
        this.realtimePositionService = realtimePositionService;
        this.landingPointService = landingPointService;
        this.airspaceApplicationService = airspaceApplicationService;
        this.violationRecordMapper = violationRecordMapper;
        this.violationPenaltyNoticeMapper = violationPenaltyNoticeMapper;
        this.aircraftMapper = aircraftMapper;
        this.notificationService = notificationService;
    }

    @PostMapping("/upload")
    public Result<Map<String, String>> upload(@RequestParam("file") MultipartFile file, HttpServletRequest request) {
        try {
            if (file.isEmpty()) {
                return Result.error("文件不能为空");
            }

            // 验证文件类型
            String contentType = file.getContentType();
            if (contentType == null || !contentType.startsWith("image/")) {
                return Result.error("只能上传图片文件");
            }

            String originalFilename = file.getOriginalFilename() == null ? "file" : file.getOriginalFilename();

            // 上传到本地存储，获取相对路径
            String relativePath = localStorageUtil.upload(file.getInputStream(), file.getSize(), originalFilename, "aircraft");

            // 构建完整 URL
            String fullUrl;
            if (uploadAccessUrlBase != null && !uploadAccessUrlBase.isEmpty()) {
                // 生产环境：使用配置的完整基础 URL（包含端口）
                // 确保 base URL 没有尾部斜杠
                String baseUrl = uploadAccessUrlBase.endsWith("/") ? uploadAccessUrlBase.substring(0, uploadAccessUrlBase.length() - 1) : uploadAccessUrlBase;
                fullUrl = baseUrl + relativePath;
            } else {
                // 开发环境：基于请求的 origin 构建
                String scheme = request.getScheme();
                String serverName = request.getServerName();
                int serverPort = request.getServerPort();
                String baseUrl = scheme + "://" + serverName + (serverPort == 80 || serverPort == 443 ? "" : ":" + serverPort);
                fullUrl = baseUrl + relativePath;
            }

            Map<String, String> result = new HashMap<>();
            result.put("url", fullUrl);
            result.put("storage", "local");
            return Result.success(result);
        } catch (Exception e) {
            log.error("文件上传失败", e);
            return Result.error("文件上传失败: " + e.getMessage());
        }
    }

    @PostMapping
    @OperationLog(action = "CREATE", module = "AIRCRAFT", description = "创建了飞行器")
    public Result<UavAircraft> create(@RequestBody UavAircraft aircraft, HttpServletRequest request) {
        try {
            Long userId = (Long) request.getAttribute("userId");
            Integer userType = (Integer) request.getAttribute("userType");

            // 管理员可以创建任意用户的飞行器，普通用户只能创建自己的
            if (userType != 3) {
                aircraft.setOwnerId(userId);
                aircraft.setApprovalStatus("PENDING"); // 普通用户创建的飞行器需要审批
            } else {
                aircraft.setApprovalStatus("APPROVED"); // 管理员直接审批通过
            }
            return Result.success(aircraftService.create(aircraft));
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @PutMapping("/{id}")
    @OperationLog(action = "UPDATE", module = "AIRCRAFT", description = "更新了飞行器")
    public Result<UavAircraft> update(@PathVariable Long id, @RequestBody UavAircraft aircraft, HttpServletRequest request) {
        try {
            Long userId = (Long) request.getAttribute("userId");
            Integer userType = (Integer) request.getAttribute("userType");

            // 检查权限：管理员可以修改任何飞行器，普通用户只能修改自己的
            UavAircraft existing = aircraftService.getById(id);
            if (existing == null) {
                return Result.error("飞行器不存在");
            }

            if (userType != 3 && !existing.getOwnerId().equals(userId)) {
                return Result.error("无权修改该飞行器");
            }

            aircraft.setId(id);
            aircraft.setApprovalStatus("PENDING"); // 修改后需要重新审批
            return Result.success(aircraftService.update(aircraft));
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @PutMapping("/{id}/approve")
    @OperationLog(action = "APPROVE", module = "AIRCRAFT")
    public Result<Void> approve(@PathVariable Long id, @RequestParam String status, @RequestParam(required = false) String remark, HttpServletRequest request) {
        try {
            Long userId = (Long) request.getAttribute("userId");
            Integer userType = (Integer) request.getAttribute("userType");

            // 只有管理员可以审批
            if (userType != 3) {
                return Result.error("无权审批");
            }

            UavAircraft aircraft = aircraftService.getById(id);
            if (aircraft == null) {
                return Result.error("飞行器不存在");
            }
            
            // 检查管理员省份权限
            SysUser admin = sysUserMapper.selectById(userId);
            String province = admin != null ? admin.getProvince() : null;
            if (province != null && !province.isEmpty()) {
                // 直接使用飞行器的省份字段
                String aircraftProvince = aircraft.getProvince();
                String adminNormalized = provinceResolverService.normalizeProvince(province);
                String aircraftNormalized = provinceResolverService.normalizeProvince(aircraftProvince);
                if (adminNormalized != null && aircraftNormalized != null && !adminNormalized.equals(aircraftNormalized)) {
                    return Result.error("无权审批其他省份的飞行器");
                }
                if (adminNormalized != null && aircraftNormalized == null) {
                    return Result.error("无法判定飞行器所属省份");
                }
            }

            aircraft.setApprovalStatus(status);
            aircraft.setApproverId(userId);
            aircraft.setApproveTime(LocalDateTime.now());
            aircraft.setApproveRemark(remark);
            aircraftService.update(aircraft);

            return Result.success();
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @DeleteMapping("/{id}")
    @OperationLog(action = "DELETE", module = "AIRCRAFT", description = "删除了飞行器")
    public Result<Void> delete(@PathVariable Long id, HttpServletRequest request) {
        try {
            Long userId = (Long) request.getAttribute("userId");
            Integer userType = (Integer) request.getAttribute("userType");

            // 检查权限：管理员可以删除任何飞行器，普通用户只能删除自己的
            UavAircraft existing = aircraftService.getById(id);
            if (existing == null) {
                return Result.error("飞行器不存在");
            }

            if (userType != 3 && !existing.getOwnerId().equals(userId)) {
                return Result.error("无权删除该飞行器");
            }

            aircraftService.delete(id);
            return Result.success();
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/{id}")
    public Result<UavAircraft> getById(@PathVariable Long id, HttpServletRequest request) {
        try {
            Long userId = (Long) request.getAttribute("userId");
            Integer userType = (Integer) request.getAttribute("userType");

            UavAircraft aircraft = aircraftService.getById(id);
            if (aircraft == null) {
                return Result.error("飞行器不存在");
            }

            // 检查权限：管理员可以查看任何飞行器，普通用户只能查看自己的
            if (userType != 3 && !aircraft.getOwnerId().equals(userId)) {
                return Result.error("无权查看该飞行器");
            }

            return Result.success(aircraft);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/my/page")
    public Result<Object> getMyAircraftPage(@RequestParam(defaultValue = "1") int page,
                                            @RequestParam(defaultValue = "8") int size,
                                            @RequestParam(required = false) String keyword,
                                            @RequestParam(required = false) Integer status,
                                            @RequestParam(required = false) String aircraftType,
                                            @RequestParam(required = false) String approvalStatus,
                                            HttpServletRequest request) {
        try {
            Long userId = (Long) request.getAttribute("userId");
            int safePage = Math.max(page, 1);
            int safeSize = Math.min(Math.max(size, 1), 100);
            int offset = (safePage - 1) * safeSize;

            Long total = aircraftService.countByQuery(userId, approvalStatus, status, aircraftType, keyword, null);
            List<UavAircraft> pageList = aircraftService.pageByQuery(userId, approvalStatus, status, aircraftType, keyword, null, offset, safeSize);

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

    @GetMapping("/my")
    public Result<List<UavAircraft>> getMyAircraft(HttpServletRequest request) {
        try {
            Long userId = (Long) request.getAttribute("userId");
            return Result.success(aircraftService.getByOwnerId(userId));
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/list/page")
    public Result<Object> listPage(@RequestParam(defaultValue = "1") int page,
                                  @RequestParam(defaultValue = "10") int size,
                                  @RequestParam(required = false) String keyword,
                                  @RequestParam(required = false) Integer status,
                                  @RequestParam(required = false) String aircraftType,
                                  @RequestParam(required = false) String approvalStatus,
                                  HttpServletRequest request) {
        try {
            Integer userType = (Integer) request.getAttribute("userType");
            Long userId = (Long) request.getAttribute("userId");

            int safePage = Math.max(page, 1);
            int safeSize = Math.min(Math.max(size, 1), 100);
            int offset = (safePage - 1) * safeSize;

            Long ownerId = userType != 3 ? userId : null;
            
            String province = null;
            if (userType == 3) {
                SysUser admin = sysUserMapper.selectById(userId);
                if (admin != null) {
                    province = admin.getProvince();
                }
            }

            Long total = aircraftService.countByQuery(ownerId, approvalStatus, status, aircraftType, keyword, province);
            List<UavAircraft> pageList = aircraftService.pageByQuery(ownerId, approvalStatus, status, aircraftType, keyword, province, offset, safeSize);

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

    @GetMapping("/pending/page")
    public Result<Object> getPendingPage(@RequestParam(defaultValue = "1") int page,
                                         @RequestParam(defaultValue = "10") int size,
                                         @RequestParam(required = false) String aircraftType,
                                         @RequestParam(required = false) String keyword,
                                         HttpServletRequest request) {
        try {
            Integer userType = (Integer) request.getAttribute("userType");
            Long userId = (Long) request.getAttribute("userId");

            // 只有管理员才能查看待审批的飞行器
            if (userType != 3) {
                return Result.error("无权查看");
            }

            UavAircraft query = new UavAircraft();
            query.setApprovalStatus("PENDING");
            if (aircraftType != null && !aircraftType.isEmpty()) {
                query.setAircraftType(aircraftType);
            }
            int safePage = Math.max(page, 1);
            int safeSize = Math.min(Math.max(size, 1), 100);
            int offset = (safePage - 1) * safeSize;
            
            String province = null;
            SysUser admin = sysUserMapper.selectById(userId);
            province = admin != null ? admin.getProvince() : null;

            Long total = aircraftService.countByQuery(null, "PENDING", null, aircraftType, keyword, province);
            List<UavAircraft> pageList = aircraftService.pageByQuery(null, "PENDING", null, aircraftType, keyword, province, offset, safeSize);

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

    @GetMapping("/my/summary")
    public Result<Map<String, Object>> getMySummary(HttpServletRequest request) {
        try {
            Long userId = (Long) request.getAttribute("userId");
            UavAircraft query = new UavAircraft();
            query.setOwnerId(userId);
            List<UavAircraft> list = aircraftService.list(query);

            long total = list == null ? 0 : list.size();
            long pending = list == null ? 0 : list.stream().filter(a -> a != null && "PENDING".equals(a.getApprovalStatus())).count();
            long approved = list == null ? 0 : list.stream().filter(a -> a != null && "APPROVED".equals(a.getApprovalStatus())).count();
            long rejected = list == null ? 0 : list.stream().filter(a -> a != null && "REJECTED".equals(a.getApprovalStatus())).count();
            BigDecimal totalLoad = BigDecimal.ZERO;
            if (list != null) {
                for (UavAircraft a : list) {
                    if (a != null && a.getMaxLoad() != null) {
                        totalLoad = totalLoad.add(a.getMaxLoad());
                    }
                }
            }

            Map<String, Object> result = new HashMap<>();
            result.put("total", total);
            result.put("pending", pending);
            result.put("approved", approved);
            result.put("rejected", rejected);
            result.put("totalLoad", totalLoad);
            return Result.success(result);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/list/summary")
    public Result<Map<String, Object>> getListSummary(HttpServletRequest request) {
        try {
            Integer userType = (Integer) request.getAttribute("userType");
            Long userId = (Long) request.getAttribute("userId");
            UavAircraft query = new UavAircraft();
            if (userType != 3) {
                query.setOwnerId(userId);
            } else {
                SysUser admin = sysUserMapper.selectById(userId);
                String province = admin != null ? admin.getProvince() : null;
                if (province != null && !province.isEmpty()) {
                    query.setProvince(province);
                }
            }
            List<UavAircraft> list = aircraftService.list(query);

            long total = list == null ? 0 : list.size();
            long pending = list == null ? 0 : list.stream().filter(a -> a != null && "PENDING".equals(a.getApprovalStatus())).count();
            long approved = list == null ? 0 : list.stream().filter(a -> a != null && "APPROVED".equals(a.getApprovalStatus())).count();
            long rejected = list == null ? 0 : list.stream().filter(a -> a != null && "REJECTED".equals(a.getApprovalStatus())).count();
            BigDecimal totalLoad = BigDecimal.ZERO;
            if (list != null) {
                for (UavAircraft a : list) {
                    if (a != null && a.getMaxLoad() != null) {
                        totalLoad = totalLoad.add(a.getMaxLoad());
                    }
                }
            }

            Map<String, Object> result = new HashMap<>();
            result.put("total", total);
            result.put("pending", pending);
            result.put("approved", approved);
            result.put("rejected", rejected);
            result.put("totalLoad", totalLoad);
            return Result.success(result);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/list")
    public Result<List<UavAircraft>> list(UavAircraft aircraft, HttpServletRequest request) {
        try {
            Integer userType = (Integer) request.getAttribute("userType");
            Long userId = (Long) request.getAttribute("userId");

            // 只有管理员才能查看所有飞行器，普通用户只能查看自己的
            if (userType != 3) {
                aircraft.setOwnerId(userId);
            } else {
                SysUser admin = sysUserMapper.selectById(userId);
                String province = admin != null ? admin.getProvince() : null;
                if (province != null && !province.isEmpty()) {
                    aircraft.setProvince(province);
                }
            }

            return Result.success(aircraftService.list(aircraft));
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @PutMapping("/{id}/status")
    public Result<Void> updateStatus(@PathVariable Long id, @RequestParam Integer status) {
        try {
            aircraftService.updateStatus(id, status);
            return Result.success();
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    // ============ 监控页面相关接口（优化后） ============

    /**
     * 获取飞行中的飞行器列表（用于3D地图显示）
     * 从任务表获取正在执行的任务对应的飞行器
     */
    @GetMapping("/flying")
    public Result<List<Map<String, Object>>> getFlyingAircrafts(HttpServletRequest request) {
        try {
            Integer userType = (Integer) request.getAttribute("userType");
            Long userId = (Long) request.getAttribute("userId");

            // 只有管理员才能查看
            if (userType != 3) {
                return Result.error("无权访问");
            }

            String province = null;
            SysUser admin = sysUserMapper.selectById(userId);
            province = admin != null ? admin.getProvince() : null;

            // 从任务表获取正在执行的任务
            List<UavTask> executingTasks = taskMapper.selectExecutingTasks(province);
            
            List<Map<String, Object>> result = new ArrayList<>();
            for (UavTask task : executingTasks) {
                if (task.getAircraftId() == null) continue;
                UavAircraft aircraft = aircraftService.getById(task.getAircraftId());
                if (aircraft == null) continue;
                
                Map<String, Object> item = new HashMap<>();
                item.put("id", aircraft.getId());
                item.put("aircraftNo", aircraft.getAircraftNo());
                item.put("aircraftName", aircraft.getAircraftName());
                item.put("aircraftType", aircraft.getAircraftType());
                item.put("pilotName", aircraft.getPilotName());
                item.put("pilotPhone", aircraft.getPilotPhone());
                item.put("taskId", task.getId());
                item.put("taskName", task.getTaskName());
                item.put("realRoutePoints", task.getRealRoutePoints());
                result.add(item);
            }
            return Result.success(result);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 获取当前时间段有已审批任务的飞行器（包含空域信息）
     */
    @GetMapping("/active")
    public Result<List<Map<String, Object>>> getActiveAircrafts(HttpServletRequest request) {
        try {
            Integer userType = (Integer) request.getAttribute("userType");
            Long userId = (Long) request.getAttribute("userId");

            // 只有管理员才能查看
            if (userType != 3) {
                return Result.error("无权访问");
            }

            String province = null;
            SysUser admin = sysUserMapper.selectById(userId);
            province = admin != null ? admin.getProvince() : null;

            // 查询当前时间段内已审批的任务
            List<UavTask> activeTasks = taskMapper.selectActiveTasks(LocalDateTime.now(), province);

            // 组装数据：飞行器 + 任务空域信息
            List<Map<String, Object>> result = new ArrayList<>();
            for (UavTask task : activeTasks) {
                if (task.getAircraftId() == null) continue;

                UavAircraft aircraft = aircraftService.getById(task.getAircraftId());
                if (aircraft == null) continue;

                Map<String, Object> item = new HashMap<>();
                // 飞行器信息
                item.put("id", aircraft.getId());
                item.put("aircraftNo", aircraft.getAircraftNo());
                item.put("aircraftName", aircraft.getAircraftName());
                item.put("aircraftType", aircraft.getAircraftType());
                item.put("pilotName", aircraft.getPilotName());
                item.put("pilotPhone", aircraft.getPilotPhone());

                // 任务信息
                item.put("taskId", task.getId());
                item.put("taskName", task.getTaskName());
                item.put("taskType", task.getTaskType());
                item.put("startTime", task.getStartTime());
                item.put("endTime", task.getEndTime());

                // 真实航线坐标（包含高度，用于三维显示）
                // 格式: [lng,lat,alt],[lng,lat,alt],...
                item.put("realRoutePoints", task.getRealRoutePoints());

                // 计划航线信息
                item.put("routeInfo", task.getRouteInfo());
                item.put("altitude", task.getAltitude());

                result.add(item);
            }

            return Result.success(result);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 获取飞行器审批详情
     */
    @GetMapping("/{id}/approval")
    public Result<Map<String, Object>> getApprovalDetail(@PathVariable Long id, HttpServletRequest request) {
        try {
            Integer userType = (Integer) request.getAttribute("userType");

            // 只有管理员才能查看审批详情
            if (userType != 3) {
                return Result.error("无权查看审批详情");
            }

            Map<String, Object> approvalDetail = aircraftService.getAircraftApprovalDetail(id);
            return Result.success(approvalDetail);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 获取待办事项（用于三维大屏展示）
     * 包含待审核的任务、飞行器等
     */
    @GetMapping("/pending-todos")
    public Result<Map<String, Object>> getPendingTodos(HttpServletRequest request) {
        try {
            Integer userType = (Integer) request.getAttribute("userType");
            Long userId = (Long) request.getAttribute("userId");

            // 只有管理员才能查看
            if (userType != 3) {
                return Result.error("无权访问");
            }

            String province = null;
            SysUser admin = sysUserMapper.selectById(userId);
            province = admin != null ? admin.getProvince() : null;
            final String finalProvince = province;

            Map<String, Object> result = new HashMap<>();
            long totalCount = 0;

            // 1. 待审核的飞行任务
            List<UavTask> pendingTasks = taskMapper.selectPageByQuery(null, null, null, null, "PENDING", province, 0, 10);
            Long pendingTaskCount = taskMapper.countByQuery(null, null, null, null, "PENDING", province);
            result.put("pendingTasks", pendingTasks.stream().map(t -> {
                Map<String, Object> item = new HashMap<>();
                item.put("id", t.getId());
                item.put("taskName", t.getTaskName());
                item.put("taskNo", t.getTaskNo());
                item.put("taskType", t.getTaskType());
                item.put("createTime", t.getCreateTime());
                item.put("startTime", t.getStartTime());
                item.put("type", "TASK");
                return item;
            }).toList());
            result.put("pendingTaskCount", pendingTaskCount);
            totalCount += pendingTaskCount != null ? pendingTaskCount : 0;

            // 2. 待审核的飞行器
            Long pendingAircraftCount = aircraftService.countByQuery(null, "PENDING", null, null, null, province);
            List<UavAircraft> pendingAircrafts = aircraftService.pageByQuery(null, "PENDING", null, null, null, province, 0, 5);
            result.put("pendingAircrafts", pendingAircrafts.stream().map(a -> {
                Map<String, Object> item = new HashMap<>();
                item.put("id", a.getId());
                item.put("aircraftName", a.getAircraftName());
                item.put("aircraftNo", a.getAircraftNo());
                item.put("aircraftType", a.getAircraftType());
                item.put("createTime", a.getCreateTime());
                item.put("type", "AIRCRAFT");
                return item;
            }).toList());
            result.put("pendingAircraftCount", pendingAircraftCount);
            totalCount += pendingAircraftCount != null ? pendingAircraftCount : 0;

            // 3. 待审核的起降地
            List<LandingPoint> pendingLandingPoints = landingPointService.getPending();
            // 按省份过滤
            List<LandingPoint> filteredLandingPoints = pendingLandingPoints;
            if (finalProvince != null && !finalProvince.isEmpty()) {
                filteredLandingPoints = pendingLandingPoints.stream()
                    .filter(p -> finalProvince.equals(p.getProvince()))
                    .toList();
            }
            result.put("pendingLandingPoints", filteredLandingPoints.stream().map(p -> {
                Map<String, Object> item = new HashMap<>();
                item.put("id", p.getId());
                item.put("pointName", p.getPointName());
                item.put("pointType", p.getPointType());
                item.put("address", p.getAddress());
                item.put("province", p.getProvince());
                // item.put("createTime", p.getCreateTime());  // 暂时移除，待数据库支持后再启用
                item.put("type", "LANDING_POINT");
                return item;
            }).toList());
            result.put("pendingLandingPointCount", filteredLandingPoints.size());
            totalCount += filteredLandingPoints.size();

            // 4. 待审核的空域申请
            List<AirspaceApplication> pendingAirspaces = airspaceApplicationService.getPendingApplications();
            // 按省份过滤
            List<AirspaceApplication> filteredAirspaces = pendingAirspaces;
            if (finalProvince != null && !finalProvince.isEmpty()) {
                filteredAirspaces = pendingAirspaces.stream()
                    .filter(a -> finalProvince.equals(a.getProvince()))
                    .toList();
            }
            result.put("pendingAirspaces", filteredAirspaces.stream().map(a -> {
                Map<String, Object> item = new HashMap<>();
                item.put("id", a.getId());
                item.put("applicationNo", a.getApplicationNo());
                item.put("purpose", a.getPurpose());
                item.put("startTime", a.getStartTime());
                item.put("endTime", a.getEndTime());
                item.put("province", a.getProvince());
                item.put("createTime", a.getCreateTime());
                item.put("type", "AIRSPACE");
                return item;
            }).toList());
            result.put("pendingAirspaceCount", filteredAirspaces.size());
            totalCount += filteredAirspaces.size();

            // 总待办数量
            result.put("totalPendingCount", totalCount);

            return Result.success(result);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 获取飞行器实时位置数据（用于三维大屏展示）
     * 直接从 aircraft_realtime_position 表查询最近5秒的飞行器位置
     * 检测异常飞行器（未注册、信息不全）并记录到违规表
     */
    @GetMapping("/realtime")
    public Result<Map<String, Object>> getRealtimePositions(HttpServletRequest request) {
        try {
            Integer userType = (Integer) request.getAttribute("userType");
            Long userId = (Long) request.getAttribute("userId");
            log.info("收到实时位置查询请求, userType={}, userId={}", userType, userId);

            // 只有管理员才能查看
            if (userType != 3) {
                log.warn("非管理员访问被拒绝, userType={}", userType);
                return Result.error("无权访问");
            }

            // 直接调用新的方法获取位置并检测异常
            Map<String, Object> result = realtimePositionService.getLatestPositionsDetectAnomalies();
            log.info("实时位置查询完成, 总数={}, 异常数={}", result.get("totalCount"), result.get("abnormalCount"));

            return Result.success(result);
        } catch (Exception e) {
            log.error("实时位置查询失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 获取飞行器真实飞行轨迹（优先从uav_task获取包含高度的轨迹）
     * @param id 飞行器ID
     * @param minutes 查询最近多少分钟的轨迹，默认30分钟
     */
    @GetMapping("/{id}/real-trajectory")
    public Result<List<Map<String, Object>>> getRealTrajectory(
            @PathVariable Long id,
            @RequestParam(defaultValue = "30") int minutes,
            HttpServletRequest request) {
        try {
            Integer userType = (Integer) request.getAttribute("userType");
            if (userType != 3) {
                return Result.error("无权访问");
            }

            // 优先从 uav_task 表获取包含高度的真实航线坐标
            UavTask currentTask = taskMapper.selectActiveTaskByAircraftId(id, LocalDateTime.now());

            List<Map<String, Object>> result = new ArrayList<>();

            if (currentTask != null && currentTask.getRealRoutePoints() != null && !currentTask.getRealRoutePoints().isEmpty()) {
                // 从 realRoutePoints 解析包含高度的轨迹点
                // 格式: [lng, lat, alt], [lng, lat, alt], ...
                String routePoints = currentTask.getRealRoutePoints();
                Integer defaultAlt = currentTask.getAltitude() != null ? currentTask.getAltitude() : 100;
                try {
                    // 移除外层方括号，分割每个点
                    String[] points = routePoints.split("\\],\\s*\\[");
                    for (String pointStr : points) {
                        pointStr = pointStr.replace("[", "").replace("]", "").trim();
                        if (pointStr.isEmpty()) continue;
                        String[] coords = pointStr.split(",");
                        if (coords.length >= 2) {
                            Map<String, Object> point = new HashMap<>();
                            point.put("lng", new BigDecimal(coords[0].trim()));
                            point.put("lat", new BigDecimal(coords[1].trim()));
                            point.put("alt", coords.length >= 3 ? Integer.parseInt(coords[2].trim()) : defaultAlt);
                            result.add(point);
                        }
                    }
                } catch (Exception e) {
                    // 解析失败，回退到实时位置表
                }
            }

            // 如果没有从任务表获取到数据，回退到实时位置表
            if (result.isEmpty()) {
                LocalDateTime endTime = LocalDateTime.now();
                LocalDateTime startTime = endTime.minusMinutes(minutes);

                List<AircraftRealtimePosition> positions = realtimePositionService.getTrajectory(id, startTime, endTime);

                for (AircraftRealtimePosition pos : positions) {
                    Map<String, Object> point = new HashMap<>();
                    point.put("lng", pos.getLocationLng());
                    point.put("lat", pos.getLocationLat());
                    point.put("alt", pos.getLocationAltitude());
                    point.put("speed", pos.getCurrentSpeed());
                    point.put("battery", pos.getCurrentBattery());
                    point.put("time", pos.getRecordTime());
                    result.add(point);
                }
            }

            return Result.success(result);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 获取异常飞行器详情（包含违规记录和异常轨迹）
     * @param violationRecordId 违规记录ID（优先使用此参数直接查询）
     * @param aircraftId 飞行器ID（可为空，陌生飞行器）
     * @param aircraftNo 飞行器编号
     */
    @GetMapping("/abnormal/detail")
    public Result<Map<String, Object>> getAbnormalAircraftDetail(
            @RequestParam(required = false) Long violationRecordId,
            @RequestParam(required = false) Long aircraftId,
            @RequestParam(required = false) String aircraftNo,
            @RequestParam(required = false) String aircraftName,
            HttpServletRequest request) {
        try {
            Integer userType = (Integer) request.getAttribute("userType");
            if (userType != 3) {
                return Result.error("无权访问");
            }

            Map<String, Object> result = new HashMap<>();

            // 1. 查询违规记录
            UavViolationRecord latestRecord = null;
            
            // 如果提供了violationRecordId，直接通过ID查询
            if (violationRecordId != null && violationRecordId > 0) {
                latestRecord = violationRecordMapper.selectById(violationRecordId);
                log.info("直接通过违规记录ID查询: violationRecordId={}, 查询结果: {}", violationRecordId, latestRecord != null ? "找到记录" : "未找到记录");
            } else {
                // 否则通过飞行器信息查询
                UavViolationRecord query = new UavViolationRecord();
                if (aircraftId != null && aircraftId > 0) {
                    query.setAircraftId(aircraftId);
                } else {
                    if (aircraftNo != null && !aircraftNo.isEmpty()) {
                        query.setAircraftNo(aircraftNo);
                    }
                    if (aircraftName != null && !aircraftName.isEmpty()) {
                        query.setAircraftName(aircraftName);
                    }
                }

                query.setStatus("PENDING");
                List<UavViolationRecord> violationRecords = violationRecordMapper.selectList(query);

                log.info("通过飞行器信息查询，aircraftId={}, aircraftNo={}, 查询到{}条违规记录",
                        aircraftId, aircraftNo, violationRecords != null ? violationRecords.size() : 0);

                // 优先选择有轨迹的违规记录
                if (violationRecords != null && !violationRecords.isEmpty()) {
                    // 先查找有轨迹的记录
                    for (UavViolationRecord record : violationRecords) {
                        if (record.getRealRoutePoints() != null && !record.getRealRoutePoints().isEmpty()) {
                            latestRecord = record;
                            log.info("找到有轨迹的违规记录ID={}, type={}", latestRecord.getId(), latestRecord.getViolationType());
                            break;
                        }
                    }
                    // 如果没有找到有轨迹的记录，则使用第一条记录（时间最新的）
                    if (latestRecord == null) {
                        latestRecord = violationRecords.get(0);
                        log.info("未找到有轨迹的记录，使用时间最新的记录ID={}, type={}", latestRecord.getId(), latestRecord.getViolationType());
                    }
                }
            }

            // 2. 根据违规记录查询飞行器基本信息
            if (latestRecord != null) {
                Long recordAircraftId = latestRecord.getAircraftId();
                if (recordAircraftId != null && recordAircraftId > 0) {
                    UavAircraft aircraft = aircraftService.getById(recordAircraftId);
                    if (aircraft != null) {
                        Map<String, Object> aircraftInfo = new HashMap<>();
                        aircraftInfo.put("id", aircraft.getId());
                        aircraftInfo.put("aircraftNo", aircraft.getAircraftNo());
                        aircraftInfo.put("aircraftName", aircraft.getAircraftName());
                        aircraftInfo.put("aircraftType", aircraft.getAircraftType());
                        aircraftInfo.put("pilotName", aircraft.getPilotName());
                        aircraftInfo.put("pilotPhone", aircraft.getPilotPhone());
                        aircraftInfo.put("ownerId", aircraft.getOwnerId());
                        result.put("aircraftInfo", aircraftInfo);
                    }
                }
            }

            // 3. 封装违规信息
            if (latestRecord != null) {
                Map<String, Object> violationInfo = new HashMap<>();
                violationInfo.put("id", latestRecord.getId());
                violationInfo.put("violationType", latestRecord.getViolationType());
                violationInfo.put("violationTypeText", getViolationTypeText(latestRecord.getViolationType()));
                violationInfo.put("severity", latestRecord.getSeverity());
                violationInfo.put("severityText", getSeverityText(latestRecord.getSeverity()));
                violationInfo.put("description", latestRecord.getDescription());
                violationInfo.put("locationLat", latestRecord.getLocationLat());
                violationInfo.put("locationLng", latestRecord.getLocationLng());
                violationInfo.put("altitude", latestRecord.getAltitude());
                violationInfo.put("violationTime", latestRecord.getViolationTime());
                violationInfo.put("status", latestRecord.getStatus());
                violationInfo.put("realRoutePoints", latestRecord.getRealRoutePoints());

                // 查询该违规记录最新处罚公告
                ViolationPenaltyNotice latestPenalty = violationPenaltyNoticeMapper.selectLatestByViolationRecordId(latestRecord.getId());
                if (latestPenalty != null) {
                    Map<String, Object> penaltyInfo = new HashMap<>();
                    penaltyInfo.put("id", latestPenalty.getId());
                    penaltyInfo.put("penaltyType", latestPenalty.getPenaltyType());
                    penaltyInfo.put("penaltyTypeText", getPenaltyTypeText(latestPenalty.getPenaltyType()));
                    penaltyInfo.put("penaltyTitle", latestPenalty.getPenaltyTitle());
                    penaltyInfo.put("penaltyContent", latestPenalty.getPenaltyContent());
                    penaltyInfo.put("penaltyStatus", latestPenalty.getPenaltyStatus());
                    penaltyInfo.put("durationHours", latestPenalty.getDurationHours());
                    penaltyInfo.put("publishTime", latestPenalty.getPublishTime());
                    penaltyInfo.put("notificationId", latestPenalty.getNotificationId());
                    violationInfo.put("latestPenalty", penaltyInfo);
                    result.put("latestPenalty", penaltyInfo);
                }

                result.put("violationInfo", violationInfo);

                // 将违规记录的位置信息也添加到根级别，方便前端使用
                result.put("locationLat", latestRecord.getLocationLat());
                result.put("locationLng", latestRecord.getLocationLng());
                result.put("altitude", latestRecord.getAltitude());
                result.put("violationTime", latestRecord.getViolationTime());

                // 解析轨迹点为数组格式
                if (latestRecord.getRealRoutePoints() != null && !latestRecord.getRealRoutePoints().isEmpty()) {
                    List<Map<String, Object>> trajectory = parseRoutePoints(latestRecord.getRealRoutePoints());
                    log.info("解析轨迹点，原始字符串长度={}, 解析后轨迹点数={}",
                            latestRecord.getRealRoutePoints().length(),
                            trajectory != null ? trajectory.size() : 0);
                    result.put("trajectory", trajectory);
                } else {
                    log.warn("违规记录ID={}没有轨迹数据，realRoutePoints=null或为空", latestRecord.getId());
                }
            } else {
                log.warn("未找到有效的违规记录");
            }

            return Result.success(result);
        } catch (Exception e) {
            log.error("获取异常飞行器详情失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 解析轨迹点字符串为坐标数组
     */
    private List<Map<String, Object>> parseRoutePoints(String routePoints) {
        List<Map<String, Object>> result = new ArrayList<>();
        if (routePoints == null || routePoints.isEmpty()) {
            log.warn("轨迹点字符串为空");
            return result;
        }

        try {
            log.info("开始解析轨迹点，原始数据: {}", routePoints);
            // 格式: [lng,lat,alt],[lng,lat,alt],...
            String[] points = routePoints.split("\\],\\s*\\[");
            log.info("分割后得到{}个轨迹点", points.length);

            for (int i = 0; i < points.length; i++) {
                String pointStr = points[i];
                pointStr = pointStr.replace("[", "").replace("]", "").trim();
                log.info("处理第{}个轨迹点: {}", i + 1, pointStr);
                if (pointStr.isEmpty()) continue;
                String[] coords = pointStr.split(",");
                if (coords.length >= 2) {
                    Map<String, Object> point = new HashMap<>();
                    point.put("lng", new BigDecimal(coords[0].trim()));
                    point.put("lat", new BigDecimal(coords[1].trim()));
                    point.put("alt", coords.length >= 3 ? Integer.parseInt(coords[2].trim()) : 100);
                    result.add(point);
                    log.info("成功解析第{}个轨迹点: lng={}, lat={}, alt={}", i + 1, point.get("lng"), point.get("lat"), point.get("alt"));
                } else {
                    log.warn("第{}个轨迹点坐标数不足: {}", i + 1, pointStr);
                }
            }
            log.info("轨迹点解析完成，共{}个有效点", result.size());
        } catch (Exception e) {
            log.error("解析轨迹点失败: {}", e.getMessage(), e);
        }
        return result;
    }

    /**
     * 获取违规类型文本
     */
    private String getViolationTypeText(String type) {
        if (type == null) return "未知";
        switch (type) {
            case "UNREGISTERED": return "未注册飞行器";
            case "BLACK_FLY": return "黑飞";
            case "INFO_INCOMPLETE": return "定位信息不全";
            case "UNAUTHORIZED_TAKEOFF": return "非法起飞";
            case "ROUTE_DEVIATION": return "航线偏离";
            case "ALTITUDE_EXCEED": return "高度超限";
            case "AIRSPACE_INTRUSION": return "空域入侵";
            case "NO_APPROVAL": return "未审批飞行";
            default: return type;
        }
    }

    /**
     * 获取处罚类型文本
     */
    private String getPenaltyTypeText(String penaltyType) {
        if (penaltyType == null) return "未知处罚";
        switch (penaltyType) {
            case "WARNING": return "警告提醒";
            case "RECTIFY": return "责令整改";
            case "SUSPEND_TASK": return "暂停当前任务";
            case "FORCE_RETURN": return "强制返航";
            case "FORCE_LAND": return "强制降落";
            case "TEMP_NO_FLY": return "临时禁飞";
            case "BLACKLIST": return "黑名单标记";
            case "LAW_ENFORCEMENT": return "移交执法/行政处罚";
            default: return penaltyType;
        }
    }

    /**
     * 获取严重程度文本
     */
    private String getSeverityText(String severity) {
        if (severity == null) return "未知";
        switch (severity) {
            case "MINOR": return "轻微";
            case "MODERATE": return "中等";
            case "MAJOR": return "严重";
            case "CRITICAL": return "危急";
            default: return severity;
        }
    }

    // ============ 违规飞行器标记处理接口 ============

    private static final Set<String> ALLOWED_PENALTY_TYPES = new HashSet<>(Set.of(
            "WARNING", "RECTIFY", "SUSPEND_TASK", "FORCE_RETURN",
            "FORCE_LAND", "TEMP_NO_FLY", "BLACKLIST", "LAW_ENFORCEMENT"
    ));

    /**
     * 发布处罚公告（创建系统公告 + 处罚公告记录）
     */
    @PutMapping("/violation/{id}/penalty/publish")
    @OperationLog(action = "UPDATE", module = "VIOLATION", description = "发布违规处罚公告")
    public Result<Map<String, Object>> publishPenaltyNotice(@PathVariable Long id,
                                                             @RequestBody PenaltyPublishRequest requestBody,
                                                             HttpServletRequest request) {
        try {
            Integer userType = (Integer) request.getAttribute("userType");
            Long userId = (Long) request.getAttribute("userId");
            if (userType != 3) {
                return Result.error("无权操作");
            }

            UavViolationRecord record = violationRecordMapper.selectById(id);
            if (record == null) {
                return Result.error("违规记录不存在");
            }

            SysUser admin = sysUserMapper.selectById(userId);
            String province = admin != null ? admin.getProvince() : null;
            if (province != null && !province.isEmpty() && record.getProvince() != null) {
                String adminNormalized = provinceResolverService.normalizeProvince(province);
                String recordNormalized = provinceResolverService.normalizeProvince(record.getProvince());
                if (adminNormalized != null && recordNormalized != null && !adminNormalized.equals(recordNormalized)) {
                    return Result.error("无权处理其他省份的违规记录");
                }
            }

            String penaltyType = requestBody != null ? requestBody.getPenaltyType() : null;
            if (penaltyType == null || !ALLOWED_PENALTY_TYPES.contains(penaltyType)) {
                return Result.error("处罚类型不合法");
            }

            String penaltyTitle = (requestBody != null && requestBody.getPenaltyTitle() != null && !requestBody.getPenaltyTitle().isBlank())
                    ? requestBody.getPenaltyTitle().trim()
                    : getPenaltyTypeText(penaltyType);
            String penaltyContent = (requestBody != null && requestBody.getPenaltyContent() != null && !requestBody.getPenaltyContent().isBlank())
                    ? requestBody.getPenaltyContent().trim()
                    : buildDefaultPenaltyContent(record, penaltyType, penaltyTitle);

            LocalDateTime now = LocalDateTime.now();

            SystemNotification notification = new SystemNotification();
            notification.setTitle("违规处罚：" + penaltyTitle);
            notification.setNotificationType("PENALTY");
            notification.setContent(penaltyContent);
            notification.setTargetType(record.getAircraftId() != null ? "AIRCRAFT" : "ALL");
            notification.setTargetAircraftId(record.getAircraftId());
            notification.setPriority("LAW_ENFORCEMENT".equals(penaltyType) || "FORCE_LAND".equals(penaltyType) ? 3 : 2);
            notification.setStartTime(now);
            notification.setEndTime(now.plusDays(7));
            notification.setIsPopup(1);
            notification.setPublishedBy(userId);
            notification.setPublishedTime(now);
            notification.setReadCount(0);
            notification.setStatus(1);
            notification.setCreateTime(now);
            notification.setUpdateTime(now);
            notificationService.create(notification);

            ViolationPenaltyNotice notice = new ViolationPenaltyNotice();
            notice.setViolationRecordId(record.getId());
            notice.setAircraftId(record.getAircraftId());
            notice.setPenaltyType(penaltyType);
            notice.setPenaltyTitle(penaltyTitle);
            notice.setPenaltyContent(penaltyContent);
            notice.setPenaltyStatus("PUBLISHED");
            notice.setDurationHours(requestBody != null ? requestBody.getDurationHours() : null);
            notice.setDecisionTime(now);
            notice.setPublishTime(now);
            notice.setOperatorId(userId);
            notice.setNotificationId(notification.getId());
            notice.setCreateTime(now);
            notice.setUpdateTime(now);
            notice.setAppealCount(0);

            // 设置受处罚用户ID
            if (record.getAircraftId() != null) {
                UavAircraft ac = aircraftService.getById(record.getAircraftId());
                if (ac != null && ac.getOwnerId() != null) {
                    notice.setOwnerId(ac.getOwnerId());
                }
            }

            violationPenaltyNoticeMapper.insert(notice);

            // 根据处罚类型设置禁飞
            if ("TEMP_NO_FLY".equals(penaltyType) || "BLACKLIST".equals(penaltyType)) {
                LocalDateTime noFlyUntil;
                if ("TEMP_NO_FLY".equals(penaltyType) && requestBody != null && requestBody.getDurationHours() != null && requestBody.getDurationHours() > 0) {
                    noFlyUntil = now.plusHours(requestBody.getDurationHours());
                } else {
                    noFlyUntil = now.plusYears(100); // BLACKLIST 永久禁飞
                }
                // 用户级禁飞：累加禁飞时间
                if (notice.getOwnerId() != null) {
                    SysUser bannedUser = sysUserMapper.selectById(notice.getOwnerId());
                    if (bannedUser != null) {
                        LocalDateTime currentNoFlyUntil = bannedUser.getNoFlyUntil();
                        if (currentNoFlyUntil == null) {
                            // 原来没有禁飞，直接设置
                            bannedUser.setNoFlyUntil(noFlyUntil);
                        } else if (currentNoFlyUntil.isAfter(now)) {
                            // 当前还在禁飞期内，累加时间
                            bannedUser.setNoFlyUntil(currentNoFlyUntil.plusHours(requestBody != null && requestBody.getDurationHours() != null ? requestBody.getDurationHours() : 0));
                        } else {
                            // 原禁飞已过期，重新设置
                            bannedUser.setNoFlyUntil(noFlyUntil);
                        }
                        sysUserMapper.updateById(bannedUser);
                    }
                }
                // 飞行器级禁飞：累加禁飞时间
                if (record.getAircraftId() != null) {
                    UavAircraft ac = aircraftService.getById(record.getAircraftId());
                    if (ac != null) {
                        LocalDateTime currentNoFlyUntil = ac.getNoFlyUntil();
                        if (currentNoFlyUntil == null) {
                            // 原来没有禁飞，直接设置
                            aircraftMapper.updateNoFlyUntil(ac.getId(), noFlyUntil);
                        } else if (currentNoFlyUntil.isAfter(now)) {
                            // 当前还在禁飞期内，累加时间
                            LocalDateTime newNoFlyUntil = currentNoFlyUntil.plusHours(requestBody != null && requestBody.getDurationHours() != null ? requestBody.getDurationHours() : 0);
                            aircraftMapper.updateNoFlyUntil(ac.getId(), newNoFlyUntil);
                        } else {
                            // 原禁飞已过期，重新设置
                            aircraftMapper.updateNoFlyUntil(ac.getId(), noFlyUntil);
                        }
                    }
                }
            }

            Map<String, Object> result = new HashMap<>();
            result.put("penaltyNoticeId", notice.getId());
            result.put("notificationId", notification.getId());
            result.put("penaltyType", penaltyType);
            result.put("penaltyTypeText", getPenaltyTypeText(penaltyType));
            result.put("penaltyTitle", penaltyTitle);
            result.put("publishTime", now);
            return Result.success(result);
        } catch (Exception e) {
            log.error("发布处罚公告失败", e);
            return Result.error(e.getMessage());
        }
    }

    private String buildDefaultPenaltyContent(UavViolationRecord record, String penaltyType, String penaltyTitle) {
        String aircraftNo = record.getAircraftNo() != null ? record.getAircraftNo() : "未知编号";
        String violationType = getViolationTypeText(record.getViolationType());
        String base = "【" + aircraftNo + "】因" + violationType + "，执行处罚：" + penaltyTitle + "。";
        switch (penaltyType) {
            case "WARNING":
                return base + "责令立即规范飞行行为。";
            case "RECTIFY":
                return base + "请在规定时限内完成整改并提交材料。";
            case "SUSPEND_TASK":
                return base + "当前任务即刻暂停，待复核后恢复。";
            case "FORCE_RETURN":
                return base + "请立即返航至起降点。";
            case "FORCE_LAND":
                return base + "请就近选择安全区域立即降落。";
            case "TEMP_NO_FLY":
                return base + "临时禁飞期间禁止执行任何飞行任务。";
            case "BLACKLIST":
                return base + "已纳入重点监管名单。";
            case "LAW_ENFORCEMENT":
                return base + "案件将移交执法并进入行政处罚流程。";
            default:
                return base;
        }
    }

    /**
     * 标记违规记录为已处理
     * @param id 违规记录ID
     */
    @PutMapping("/violation/{id}/process")
    @OperationLog(action = "UPDATE", module = "VIOLATION", description = "标记违规记录为已处理")
    public Result<Void> markViolationProcessed(@PathVariable Long id, HttpServletRequest request) {
        try {
            Integer userType = (Integer) request.getAttribute("userType");
            Long userId = (Long) request.getAttribute("userId");

            if (userType != 3) {
                return Result.error("无权操作");
            }

            UavViolationRecord record = violationRecordMapper.selectById(id);
            if (record == null) {
                return Result.error("违规记录不存在");
            }

            // 检查省份权限
            SysUser admin = sysUserMapper.selectById(userId);
            String province = admin != null ? admin.getProvince() : null;
            if (province != null && !province.isEmpty() && record.getProvince() != null) {
                String adminNormalized = provinceResolverService.normalizeProvince(province);
                String recordNormalized = provinceResolverService.normalizeProvince(record.getProvince());
                if (adminNormalized != null && recordNormalized != null && !adminNormalized.equals(recordNormalized)) {
                    return Result.error("无权处理其他省份的违规记录");
                }
            }

            violationRecordMapper.updateProcessedStatus(id, 1, userId);
            return Result.success();
        } catch (Exception e) {
            log.error("标记违规记录已处理失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 切换黑飞标记
     * @param id 违规记录ID
     */
    @PutMapping("/violation/{id}/blackfly")
    @OperationLog(action = "UPDATE", module = "VIOLATION", description = "切换黑飞标记")
    public Result<Void> toggleBlackFly(@PathVariable Long id, HttpServletRequest request) {
        try {
            Integer userType = (Integer) request.getAttribute("userType");
            Long userId = (Long) request.getAttribute("userId");

            if (userType != 3) {
                return Result.error("无权操作");
            }

            UavViolationRecord record = violationRecordMapper.selectById(id);
            if (record == null) {
                return Result.error("违规记录不存在");
            }

            // 检查省份权限
            SysUser admin = sysUserMapper.selectById(userId);
            String province = admin != null ? admin.getProvince() : null;
            if (province != null && !province.isEmpty() && record.getProvince() != null) {
                String adminNormalized = provinceResolverService.normalizeProvince(province);
                String recordNormalized = provinceResolverService.normalizeProvince(record.getProvince());
                if (adminNormalized != null && recordNormalized != null && !adminNormalized.equals(recordNormalized)) {
                    return Result.error("无权处理其他省份的违规记录");
                }
            }

            // 切换状态
            int newStatus = (record.getIsBlackFly() != null && record.getIsBlackFly() == 1) ? 0 : 1;
            violationRecordMapper.updateBlackFlyStatus(id, newStatus);
            return Result.success();
        } catch (Exception e) {
            log.error("切换黑飞标记失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 获取黑飞统计
     */
    @GetMapping("/violation/blackfly/stats")
    public Result<Map<String, Object>> getBlackFlyStats(HttpServletRequest request) {
        try {
            Integer userType = (Integer) request.getAttribute("userType");
            Long userId = (Long) request.getAttribute("userId");

            if (userType != 3) {
                return Result.error("无权访问");
            }

            String province = null;
            SysUser admin = sysUserMapper.selectById(userId);
            province = admin != null ? admin.getProvince() : null;

            Long blackFlyCount = violationRecordMapper.countBlackFly(province);
            List<UavViolationRecord> blackFlyList = violationRecordMapper.selectBlackFlyList(province);

            Map<String, Object> result = new HashMap<>();
            result.put("blackFlyCount", blackFlyCount != null ? blackFlyCount : 0);
            result.put("blackFlyList", blackFlyList.stream().map(r -> {
                Map<String, Object> item = new HashMap<>();
                item.put("id", r.getId());
                item.put("aircraftNo", r.getAircraftNo());
                item.put("aircraftName", r.getAircraftName());
                item.put("violationType", r.getViolationType());
                item.put("violationTypeText", getViolationTypeText(r.getViolationType()));
                item.put("description", r.getDescription());
                item.put("locationLat", r.getLocationLat());
                item.put("locationLng", r.getLocationLng());
                item.put("violationTime", r.getViolationTime());
                item.put("province", r.getProvince());
                return item;
            }).toList());
            return Result.success(result);
        } catch (Exception e) {
            log.error("获取黑飞统计失败", e);
            return Result.error(e.getMessage());
        }
    }

    public static class PenaltyPublishRequest {
        private String penaltyType;
        private String penaltyTitle;
        private String penaltyContent;
        private Integer durationHours;

        public String getPenaltyType() {
            return penaltyType;
        }

        public void setPenaltyType(String penaltyType) {
            this.penaltyType = penaltyType;
        }

        public String getPenaltyTitle() {
            return penaltyTitle;
        }

        public void setPenaltyTitle(String penaltyTitle) {
            this.penaltyTitle = penaltyTitle;
        }

        public String getPenaltyContent() {
            return penaltyContent;
        }

        public void setPenaltyContent(String penaltyContent) {
            this.penaltyContent = penaltyContent;
        }

        public Integer getDurationHours() {
            return durationHours;
        }

        public void setDurationHours(Integer durationHours) {
            this.durationHours = durationHours;
        }
    }

    // ============ 处罚管理接口 ============

    /**
     * 获取用户的违规记录（包含最新处罚信息）
     * 用户可以查看:
     * 1. 自己被处罚的违规记录(通过ownerId直接关联)
     * 2. 自己拥有的飞行器的违规记录
     */
    @GetMapping("/violations/my")
    public Result<List<Map<String, Object>>> getMyViolations(HttpServletRequest request) {
        try {
            Long userId = (Long) request.getAttribute("userId");

            // 用于去重的Set，避免重复显示
            Set<Long> violationRecordIds = new HashSet<>();

            // 1. 查询该用户的处罚记录（通过ownerId）
            List<ViolationPenaltyNotice> penalties = violationPenaltyNoticeMapper.selectByOwnerId(userId);
            if (penalties != null) {
                for (ViolationPenaltyNotice penalty : penalties) {
                    if (penalty.getViolationRecordId() != null) {
                        violationRecordIds.add(penalty.getViolationRecordId());
                    }
                }
            }

            // 2. 查询该用户拥有的飞行器
            UavAircraft aircraftQuery = new UavAircraft();
            aircraftQuery.setOwnerId(userId);
            List<UavAircraft> userAircrafts = aircraftService.list(aircraftQuery);

            if (userAircrafts != null && !userAircrafts.isEmpty()) {
                // 收集所有飞行器ID
                List<Long> aircraftIds = userAircrafts.stream()
                        .map(UavAircraft::getId)
                        .filter(id -> id != null)
                        .toList();

                // 查询这些飞行器的违规记录
                for (Long aircraftId : aircraftIds) {
                    UavViolationRecord query = new UavViolationRecord();
                    query.setAircraftId(aircraftId);
                    List<UavViolationRecord> records = violationRecordMapper.selectList(query);
                    if (records != null) {
                        for (UavViolationRecord record : records) {
                            if (record.getId() != null) {
                                violationRecordIds.add(record.getId());
                            }
                        }
                    }
                }
            }

            if (violationRecordIds.isEmpty()) {
                return Result.success(new ArrayList<>());
            }

            // 组装结果
            List<Map<String, Object>> result = new ArrayList<>();
            for (Long violationRecordId : violationRecordIds) {
                UavViolationRecord record = violationRecordMapper.selectById(violationRecordId);
                if (record == null) continue;

                // 获取该违规记录的最新处罚
                ViolationPenaltyNotice latestPenalty = violationPenaltyNoticeMapper.selectLatestByViolationRecordId(violationRecordId);

                Map<String, Object> item = new HashMap<>();
                item.put("id", record.getId());
                item.put("violationType", record.getViolationType());
                item.put("description", record.getDescription());
                item.put("createTime", record.getCreateTime());
                item.put("violationTime", record.getViolationTime());
                item.put("handleTime", record.getHandleTime());

                if (latestPenalty != null) {
                    Map<String, Object> penaltyInfo = new HashMap<>();
                    penaltyInfo.put("id", latestPenalty.getId());
                    penaltyInfo.put("penaltyType", latestPenalty.getPenaltyType());
                    penaltyInfo.put("penaltyTypeText", getPenaltyTypeText(latestPenalty.getPenaltyType()));
                    penaltyInfo.put("penaltyStatus", latestPenalty.getPenaltyStatus());
                    penaltyInfo.put("penaltyTitle", latestPenalty.getPenaltyTitle());
                    penaltyInfo.put("penaltyContent", latestPenalty.getPenaltyContent());
                    penaltyInfo.put("durationHours", latestPenalty.getDurationHours());
                    penaltyInfo.put("publishTime", latestPenalty.getPublishTime());
                    penaltyInfo.put("appealCount", latestPenalty.getAppealCount() != null ? latestPenalty.getAppealCount() : 0);
                    penaltyInfo.put("appealReason", latestPenalty.getAppealReason());
                    penaltyInfo.put("appealTime", latestPenalty.getAppealTime());
                    item.put("latestPenalty", penaltyInfo);
                }

                result.add(item);
            }

            // 按创建时间倒序排列
            result.sort((a, b) -> {
                LocalDateTime timeA = (LocalDateTime) a.get("createTime");
                LocalDateTime timeB = (LocalDateTime) b.get("createTime");
                if (timeA == null && timeB == null) return 0;
                if (timeA == null) return 1;
                if (timeB == null) return -1;
                return timeB.compareTo(timeA);
            });

            return Result.success(result);
        } catch (Exception e) {
            log.error("获取用户违规记录失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 获取当前用户的总禁飞剩余时间
     */
    @GetMapping("/violations/my/no-fly-status")
    public Result<Map<String, Object>> getMyNoFlyStatus(HttpServletRequest request) {
        try {
            Long userId = (Long) request.getAttribute("userId");
            LocalDateTime now = LocalDateTime.now();

            // 获取用户的禁飞时间
            SysUser user = sysUserMapper.selectById(userId);
            Map<String, Object> result = new HashMap<>();

            if (user != null && user.getNoFlyUntil() != null && user.getNoFlyUntil().isAfter(now)) {
                // 计算剩余时间
                long remainingSeconds = java.time.Duration.between(now, user.getNoFlyUntil()).getSeconds();
                long remainingHours = remainingSeconds / 3600;
                long remainingMinutes = (remainingSeconds % 3600) / 60;

                result.put("isBanned", true);
                result.put("noFlyUntil", user.getNoFlyUntil());
                result.put("remainingHours", remainingHours);
                result.put("remainingMinutes", remainingMinutes);
                result.put("remainingText", formatRemainingTime(user.getNoFlyUntil()));
            } else {
                result.put("isBanned", false);
                result.put("noFlyUntil", null);
                result.put("remainingHours", 0);
                result.put("remainingMinutes", 0);
                result.put("remainingText", "无禁飞限制");
            }

            // 获取该用户所有飞行器的禁飞状态
            UavAircraft aircraftQuery = new UavAircraft();
            aircraftQuery.setOwnerId(userId);
            List<UavAircraft> userAircrafts = aircraftService.list(aircraftQuery);

            List<Map<String, Object>> bannedAircrafts = new ArrayList<>();
            for (UavAircraft aircraft : userAircrafts) {
                if (aircraft.getNoFlyUntil() != null && aircraft.getNoFlyUntil().isAfter(now)) {
                    Map<String, Object> aircraftInfo = new HashMap<>();
                    aircraftInfo.put("id", aircraft.getId());
                    aircraftInfo.put("aircraftNo", aircraft.getAircraftNo());
                    aircraftInfo.put("aircraftName", aircraft.getAircraftName());
                    aircraftInfo.put("noFlyUntil", aircraft.getNoFlyUntil());
                    aircraftInfo.put("remainingText", formatRemainingTime(aircraft.getNoFlyUntil()));
                    bannedAircrafts.add(aircraftInfo);
                }
            }

            result.put("bannedAircrafts", bannedAircrafts);
            result.put("bannedAircraftCount", bannedAircrafts.size());

            return Result.success(result);
        } catch (Exception e) {
            log.error("获取用户禁飞状态失败", e);
            return Result.error(e.getMessage());
        }
    }

    private String formatRemainingTime(LocalDateTime noFlyUntil) {
        if (noFlyUntil == null) return "—";

        LocalDateTime now = LocalDateTime.now();
        if (noFlyUntil.isBefore(now)) {
            return "✅ 已解除";
        }

        long diffMs = java.time.Duration.between(now, noFlyUntil).toMillis();
        long diffHours = diffMs / (1000 * 60 * 60);
        long diffMinutes = (diffMs % (1000 * 60 * 60)) / (1000 * 60);

        if (diffHours > 24) {
            long days = diffHours / 24;
            long hours = diffHours % 24;
            return String.format("📢 还需禁飞 %d 天 %d 小时", days, hours);
        } else if (diffHours > 0) {
            return String.format("📢 还需禁飞 %d 小时 %d 分钟", diffHours, diffMinutes);
        } else {
            return String.format("📢 还需禁飞 %d 分钟", diffMinutes);
        }
    }

    /**
     * 获取处罚列表（管理员）
     */
    @GetMapping("/penalties")
    public Result<List<Map<String, Object>>> listPenalties(
            @RequestParam(required = false) String penaltyStatus,
            @RequestParam(required = false) String penaltyTypes,
            HttpServletRequest request) {
        try {
            Integer userType = (Integer) request.getAttribute("userType");
            if (userType != 3) {
                return Result.error("无权操作");
            }
            List<ViolationPenaltyNotice> list = violationPenaltyNoticeMapper.selectAllByQuery(penaltyStatus, penaltyTypes);
            List<Map<String, Object>> result = new ArrayList<>();
            for (ViolationPenaltyNotice p : list) {
                Map<String, Object> item = new HashMap<>();
                item.put("id", p.getId());
                item.put("violationRecordId", p.getViolationRecordId());
                item.put("aircraftId", p.getAircraftId());
                item.put("penaltyType", p.getPenaltyType());
                item.put("penaltyTypeText", getPenaltyTypeText(p.getPenaltyType()));
                item.put("penaltyTitle", p.getPenaltyTitle());
                item.put("penaltyContent", p.getPenaltyContent());
                item.put("penaltyStatus", p.getPenaltyStatus());
                item.put("durationHours", p.getDurationHours());
                item.put("decisionTime", p.getDecisionTime());
                item.put("publishTime", p.getPublishTime());
                item.put("createTime", p.getCreateTime());
                item.put("appealCount", p.getAppealCount() != null ? p.getAppealCount() : 0);
                item.put("appealReason", p.getAppealReason());
                item.put("appealTime", p.getAppealTime());
                item.put("ownerId", p.getOwnerId());

                // 获取飞行器编号
                if (p.getAircraftId() != null) {
                    UavAircraft aircraft = aircraftService.getById(p.getAircraftId());
                    if (aircraft != null) {
                        item.put("aircraftNo", aircraft.getAircraftNo());
                        item.put("aircraftName", aircraft.getAircraftName());
                    }
                }
                // 如果飞行器编号为空，从违规记录获取
                if (!item.containsKey("aircraftNo") && p.getViolationRecordId() != null) {
                    UavViolationRecord record = violationRecordMapper.selectById(p.getViolationRecordId());
                    if (record != null) {
                        item.put("aircraftNo", record.getAircraftNo());
                        item.put("aircraftName", record.getAircraftName());
                    }
                }
                if (!item.containsKey("aircraftNo")) {
                    item.put("aircraftNo", "");
                }
                if (!item.containsKey("aircraftName")) {
                    item.put("aircraftName", "");
                }

                result.add(item);
            }
            return Result.success(result);
        } catch (Exception e) {
            log.error("获取处罚列表失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 撤销处罚
     */
    @PutMapping("/penalty/{id}/revoke")
    @OperationLog(action = "UPDATE", module = "PENALTY", description = "撤销处罚")
    public Result<Void> revokePenalty(@PathVariable Long id, HttpServletRequest request) {
        try {
            Integer userType = (Integer) request.getAttribute("userType");
            if (userType != 3) {
                return Result.error("无权操作");
            }
            ViolationPenaltyNotice penalty = violationPenaltyNoticeMapper.selectById(id);
            if (penalty == null) {
                return Result.error("处罚记录不存在");
            }
            if ("REVOKED".equals(penalty.getPenaltyStatus())) {
                return Result.error("该处罚已被撤销");
            }
            violationPenaltyNoticeMapper.updateStatus(id, "REVOKED", java.time.LocalDateTime.now());

            // 如果撤销的是禁飞类处罚，清除禁飞时间
            if ("TEMP_NO_FLY".equals(penalty.getPenaltyType()) || "BLACKLIST".equals(penalty.getPenaltyType())) {
                // 清除用户禁飞（仅当没有其他生效的禁飞处罚时）
                if (penalty.getOwnerId() != null) {
                    List<ViolationPenaltyNotice> otherActive = violationPenaltyNoticeMapper.selectByOwnerId(penalty.getOwnerId()).stream()
                            .filter(p -> !p.getId().equals(id))
                            .filter(p -> "PUBLISHED".equals(p.getPenaltyStatus()) || "APPEALING".equals(p.getPenaltyStatus()) || "APPEAL_REJECTED".equals(p.getPenaltyStatus()))
                            .filter(p -> "TEMP_NO_FLY".equals(p.getPenaltyType()) || "BLACKLIST".equals(p.getPenaltyType()))
                            .toList();
                    if (otherActive.isEmpty()) {
                        SysUser bannedUser = sysUserMapper.selectById(penalty.getOwnerId());
                        if (bannedUser != null) {
                            bannedUser.setNoFlyUntil(null);
                            sysUserMapper.updateById(bannedUser);
                        }
                    }
                }
                // 清除飞行器禁飞
                if (penalty.getAircraftId() != null) {
                    List<ViolationPenaltyNotice> otherActive = violationPenaltyNoticeMapper.selectAllByQuery(null, null).stream()
                            .filter(p -> !p.getId().equals(id))
                            .filter(p -> penalty.getAircraftId().equals(p.getAircraftId()))
                            .filter(p -> "PUBLISHED".equals(p.getPenaltyStatus()) || "APPEALING".equals(p.getPenaltyStatus()) || "APPEAL_REJECTED".equals(p.getPenaltyStatus()))
                            .filter(p -> "TEMP_NO_FLY".equals(p.getPenaltyType()) || "BLACKLIST".equals(p.getPenaltyType()))
                            .toList();
                    if (otherActive.isEmpty()) {
                        aircraftMapper.updateNoFlyUntil(penalty.getAircraftId(), null);
                    }
                }
            }
            return Result.success();
        } catch (Exception e) {
            log.error("撤销处罚失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 用户提交申诉
     */
    @PutMapping("/penalty/{id}/appeal")
    @OperationLog(action = "UPDATE", module = "PENALTY", description = "提交处罚申诉")
    public Result<Void> submitAppeal(@PathVariable Long id,
                                      @RequestBody Map<String, String> body,
                                      HttpServletRequest request) {
        try {
            Long userId = (Long) request.getAttribute("userId");
            ViolationPenaltyNotice penalty = violationPenaltyNoticeMapper.selectById(id);
            if (penalty == null) {
                return Result.error("处罚记录不存在");
            }
            // 检查权限：只有受处罚的用户才能申诉
            if (penalty.getOwnerId() != null && !penalty.getOwnerId().equals(userId)) {
                return Result.error("无权操作该处罚记录");
            }

            String action = body.get("action");
            // 用户提交申诉
            if ("SUBMIT".equals(action)) {
                if (!"PUBLISHED".equals(penalty.getPenaltyStatus())) {
                    return Result.error("当前状态不支持申诉");
                }
                String reason = body.get("reason");
                if (reason == null || reason.trim().isEmpty()) {
                    return Result.error("请输入申诉理由");
                }
                int appealCount = penalty.getAppealCount() != null ? penalty.getAppealCount() + 1 : 1;
                violationPenaltyNoticeMapper.updateAppealInfo(id, "APPEALING", reason.trim(), java.time.LocalDateTime.now(), appealCount);
                return Result.success();
            } else {
                return Result.error("无效的操作类型");
            }
        } catch (Exception e) {
            log.error("提交申诉失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 管理员处理申诉（通过/驳回）
     */
    @PutMapping("/penalty/{id}/appeal/admin")
    @OperationLog(action = "UPDATE", module = "PENALTY", description = "处理申诉")
    public Result<Void> handleAppeal(@PathVariable Long id,
                                      @RequestBody Map<String, String> body,
                                      HttpServletRequest request) {
        try {
            LocalDateTime now = LocalDateTime.now();
            Integer userType = (Integer) request.getAttribute("userType");
            if (userType != 3) {
                return Result.error("无权操作");
            }
            ViolationPenaltyNotice penalty = violationPenaltyNoticeMapper.selectById(id);
            if (penalty == null) {
                return Result.error("处罚记录不存在");
            }
            String action = body.get("action"); // APPROVE-通过申诉(撤销处罚), REJECT-驳回申诉
            if ("APPROVE".equals(action)) {
                violationPenaltyNoticeMapper.updateStatus(id, "APPEAL_APPROVED", java.time.LocalDateTime.now());
                // 申诉通过时，扣减禁飞时间
                if ("TEMP_NO_FLY".equals(penalty.getPenaltyType()) || "BLACKLIST".equals(penalty.getPenaltyType())) {
                    Integer durationHours = penalty.getDurationHours();
                    if (durationHours != null && durationHours > 0) {
                        // 扣减用户禁飞时间
                        if (penalty.getOwnerId() != null) {
                            SysUser bannedUser = sysUserMapper.selectById(penalty.getOwnerId());
                            if (bannedUser != null && bannedUser.getNoFlyUntil() != null) {
                                LocalDateTime newNoFlyUntil = bannedUser.getNoFlyUntil().minusHours(durationHours);
                                // 确保不小于当前时间
                                if (newNoFlyUntil.isBefore(now)) {
                                    newNoFlyUntil = null; // 禁飞结束
                                }
                                bannedUser.setNoFlyUntil(newNoFlyUntil);
                                sysUserMapper.updateById(bannedUser);
                            }
                        }
                        // 扣减飞行器禁飞时间
                        if (penalty.getAircraftId() != null) {
                            UavAircraft ac = aircraftService.getById(penalty.getAircraftId());
                            if (ac != null && ac.getNoFlyUntil() != null) {
                                LocalDateTime newNoFlyUntil = ac.getNoFlyUntil().minusHours(durationHours);
                                // 确保不小于当前时间
                                if (newNoFlyUntil.isBefore(now)) {
                                    newNoFlyUntil = null; // 禁飞结束
                                }
                                aircraftMapper.updateNoFlyUntil(ac.getId(), newNoFlyUntil);
                            }
                        }
                    }
                }
            } else if ("REJECT".equals(action)) {
                violationPenaltyNoticeMapper.updateStatus(id, "APPEAL_REJECTED", java.time.LocalDateTime.now());
            } else {
                return Result.error("无效的操作类型");
            }
            return Result.success();
        } catch (Exception e) {
            log.error("处理申诉失败", e);
            return Result.error(e.getMessage());
        }
    }
}
