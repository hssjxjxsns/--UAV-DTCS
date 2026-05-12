package com.csu.cityuavdtcs.config;

import com.csu.cityuavdtcs.entity.*;
import com.csu.cityuavdtcs.mapper.*;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonPropertyDescription;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.function.FunctionToolCallback;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * AI Function Calling 配置 (MCP风格的工具调用)
 * 注册可供AI调用的函数，实现特定方向的结构化回复
 *
 * 权限控制：通过 RequestContextHolder 获取当前HTTP请求中的 userId / userType，
 * 涉及用户数据的工具会校验当前用户只能查自己的数据（userId 一致），
 * 管理员工具会校验 userType 必须为管理员(2)。
 */
@Configuration
public class AiFunctionConfig {

    private static final Logger log = LoggerFactory.getLogger(AiFunctionConfig.class);

    // ============ 上下文获取工具方法 ============

    /**
     * 从当前请求上下文中获取 userId
     */
    private Long getCurrentUserId() {
        ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attrs == null) {
            log.warn("无法获取请求上下文，RequestContextHolder 返回 null");
            return null;
        }
        HttpServletRequest request = attrs.getRequest();
        Object userId = request.getAttribute("userId");
        if (userId == null) {
            log.warn("请求上下文中不存在 userId，可能未经过认证拦截器");
            return null;
        }
        return (Long) userId;
    }

    /**
     * 从当前请求上下文中获取 userType
     */
    private Integer getCurrentUserType() {
        ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attrs == null) return null;
        Object userType = attrs.getRequest().getAttribute("userType");
        return userType != null ? (Integer) userType : null;
    }

    /**
     * 校验当前用户是否为管理员（userType=3为管理员）
     */
    private boolean isAdmin() {
        Integer userType = getCurrentUserType();
        return userType != null && userType == 3;
    }

    // ============ 用户端函数 ============

    /**
     * 获取当前用户身份信息 - 供AI了解用户基本信息（姓名、手机号、类型等）
     */
    @Bean
    public ToolCallback getCurrentUserInfo(SysUserMapper userMapper) {
        return FunctionToolCallback
                .builder("getCurrentUserInfo",
                        (UserInfoRequest request) -> {
                            try {
                                Long currentUserId = getCurrentUserId();
                                if (currentUserId == null) {
                                    return new UserInfoResponse(false, "未登录或认证信息缺失", null, null, null, null, null);
                                }
                                SysUser user = userMapper.selectById(currentUserId);
                                if (user == null) {
                                    return new UserInfoResponse(false, "用户信息不存在", null, null, null, null, null);
                                }
                                return new UserInfoResponse(
                                        true, "查询成功",
                                        user.getRealName(),
                                        user.getPhone(),
                                        user.getUserType() == 1 ? "个人" : user.getUserType() == 2 ? "企业" : "未知",
                                        user.getProvince(),
                                        currentUserId
                                );
                            } catch (Exception e) {
                                log.error("获取用户信息失败", e);
                                return new UserInfoResponse(false, "查询失败: " + e.getMessage(), null, null, null, null, null);
                            }
                        })
                .description("获取当前登录用户的身份信息，包括姓名、手机号、用户类型、省份等。无需传入参数，系统自动使用当前用户身份。")
                .inputType(UserInfoRequest.class)
                .build();
    }

    /**
     * 获取当前天气数据 - 供AI判断飞行条件
     */
    @Bean
    public ToolCallback getCurrentWeather(WeatherDataMapper weatherDataMapper) {
        return FunctionToolCallback
                .builder("getCurrentWeather",
                        (WeatherRequest request) -> {
                            try {
                                List<WeatherData> latestList = weatherDataMapper.selectLatestAll();
                                if (latestList == null || latestList.isEmpty()) {
                                    return new WeatherResponse(false, "暂无气象数据", null, null, null, null, null, null, null, null, null);
                                }
                                WeatherData latest = latestList.get(0);
                                String flightAdvice = evaluateFlightWeather(latest);
                                return new WeatherResponse(
                                        true, "获取成功",
                                        latest.getTemperature() != null ? latest.getTemperature().doubleValue() : null,
                                        latest.getHumidity() != null ? latest.getHumidity().doubleValue() : null,
                                        latest.getWindSpeed() != null ? latest.getWindSpeed().doubleValue() : null,
                                        latest.getWindDirection(),
                                        latest.getVisibility() != null ? latest.getVisibility().doubleValue() : null,
                                        latest.getWeatherCondition(),
                                        latest.getPrecipitation() != null ? latest.getPrecipitation().doubleValue() : null,
                                        latest.getStationName(),
                                        flightAdvice
                                );
                            } catch (Exception e) {
                                log.error("获取天气数据失败", e);
                                return new WeatherResponse(false, "获取失败: " + e.getMessage(), null, null, null, null, null, null, null, null, null);
                            }
                        })
                .description("获取当前气象数据，包括温度、湿度、风速、风向、能见度、天气状况等，用于判断是否适合飞行")
                .inputType(WeatherRequest.class)
                .build();
    }

    /**
     * 查询用户飞行器 - 供AI了解用户可用的飞行器
     * 权限：强制使用当前登录用户的 userId，防止越权查询其他用户的飞行器
     */
    @Bean
    public ToolCallback getUserAircraft(UavAircraftMapper aircraftMapper) {
        return FunctionToolCallback
                .builder("getUserAircraft",
                        (UserAircraftRequest request) -> {
                            try {
                                Long currentUserId = getCurrentUserId();
                                if (currentUserId == null) {
                                    return new UserAircraftResponse(false, "未登录或认证信息缺失，无法查询", Collections.emptyList());
                                }
                                List<UavAircraft> aircrafts = aircraftMapper.selectByOwnerId(currentUserId);
                                if (aircrafts == null || aircrafts.isEmpty()) {
                                    return new UserAircraftResponse(true, "该用户暂无注册飞行器", Collections.emptyList());
                                }
                                List<AircraftInfo> infos = aircrafts.stream().map(ac ->
                                        new AircraftInfo(
                                                ac.getId(), ac.getAircraftNo(), ac.getAircraftName(),
                                                ac.getAircraftType(), ac.getStatus(), ac.getApprovalStatus(),
                                                ac.getMaxAltitude(), ac.getMaxSpeed(), ac.getBatteryLife(),
                                                ac.getMaxLoad() != null ? ac.getMaxLoad().doubleValue() : null
                                        )
                                ).collect(Collectors.toList());
                                return new UserAircraftResponse(true, "查询成功", infos);
                            } catch (Exception e) {
                                log.error("查询用户飞行器失败", e);
                                return new UserAircraftResponse(false, "查询失败: " + e.getMessage(), Collections.emptyList());
                            }
                        })
                .description("查询当前登录用户注册的飞行器列表，包括飞行器编号、名称、类型、状态、审批状态等。无需传入userId，系统会自动使用当前用户身份。")
                .inputType(UserAircraftRequest.class)
                .build();
    }

    /**
     * 查询可用空域 - 供AI推荐飞行空域
     */
    @Bean
    public ToolCallback getAvailableAirspace(AirspaceMapper airspaceMapper) {
        return FunctionToolCallback
                .builder("getAvailableAirspace",
                        (AirspaceRequest request) -> {
                            try {
                                List<Airspace> airspaces = airspaceMapper.selectEnabled();
                                if (airspaces == null || airspaces.isEmpty()) {
                                    return new AirspaceResponse(true, "暂无可用空域", Collections.emptyList());
                                }
                                List<AirspaceInfo> infos = airspaces.stream()
                                        .filter(a -> "OPEN".equals(a.getAirspaceType()) || "RESTRICTED".equals(a.getAirspaceType()))
                                        .limit(10)
                                        .map(a -> new AirspaceInfo(
                                                a.getId(), a.getAirspaceName(), a.getAirspaceType(),
                                                a.getMinAltitude(), a.getMaxAltitude(),
                                                a.getShapeType(), a.getDescription()
                                        )).collect(Collectors.toList());
                                return new AirspaceResponse(true, "查询成功", infos);
                            } catch (Exception e) {
                                log.error("查询可用空域失败", e);
                                return new AirspaceResponse(false, "查询失败: " + e.getMessage(), Collections.emptyList());
                            }
                        })
                .description("查询当前可用的飞行空域列表，包括空域名称、类型、高度范围等信息，用于推荐合适的飞行区域")
                .inputType(AirspaceRequest.class)
                .build();
    }

    /**
     * 查询禁飞区 - 供AI提醒安全信息
     */
    @Bean
    public ToolCallback getNoFlyZones(AirspaceMapper airspaceMapper) {
        return FunctionToolCallback
                .builder("getNoFlyZones",
                        (NoFlyZoneRequest request) -> {
                            try {
                                List<Airspace> prohibited = airspaceMapper.selectListByType("PROHIBITED");
                                if (prohibited == null || prohibited.isEmpty()) {
                                    return new NoFlyZoneResponse(true, "暂无禁飞区数据", Collections.emptyList());
                                }
                                List<NoFlyZoneInfo> infos = prohibited.stream().limit(10).map(a ->
                                        new NoFlyZoneInfo(a.getId(), a.getAirspaceName(), a.getNoFlyReason(),
                                                a.getNoFlyStartTime() != null ? a.getNoFlyStartTime().toString() : null,
                                                a.getNoFlyEndTime() != null ? a.getNoFlyEndTime().toString() : null,
                                                a.getDescription())
                                ).collect(Collectors.toList());
                                return new NoFlyZoneResponse(true, "查询成功", infos);
                            } catch (Exception e) {
                                log.error("查询禁飞区失败", e);
                                return new NoFlyZoneResponse(false, "查询失败: " + e.getMessage(), Collections.emptyList());
                            }
                        })
                .description("查询当前禁飞区列表，用于提醒用户避开禁飞区域，包括禁飞原因和禁飞时段")
                .inputType(NoFlyZoneRequest.class)
                .build();
    }

    /**
     * 查询用户历史任务 - 供AI分析往期飞行数据
     * 权限：强制使用当前登录用户的 userId
     */
    @Bean
    public ToolCallback getUserTaskHistory(UavTaskMapper taskMapper) {
        return FunctionToolCallback
                .builder("getUserTaskHistory",
                        (UserTaskHistoryRequest request) -> {
                            try {
                                Long currentUserId = getCurrentUserId();
                                if (currentUserId == null) {
                                    return new UserTaskHistoryResponse(false, "未登录或认证信息缺失，无法查询", 0, 0, 0, Collections.emptyList());
                                }
                                List<UavTask> tasks = taskMapper.selectByCreatorId(currentUserId);
                                if (tasks == null || tasks.isEmpty()) {
                                    return new UserTaskHistoryResponse(true, "该用户暂无历史任务", 0, 0, 0, Collections.emptyList());
                                }
                                long completed = tasks.stream().filter(t -> "COMPLETED".equals(t.getStatus())).count();
                                long cancelled = tasks.stream().filter(t -> "CANCELLED".equals(t.getStatus())).count();
                                double avgAltitude = tasks.stream()
                                        .filter(t -> t.getAltitude() != null)
                                        .mapToInt(UavTask::getAltitude)
                                        .average().orElse(0);

                                List<TaskInfo> taskInfos = tasks.stream().limit(15).map(t ->
                                        new TaskInfo(t.getId(), t.getTaskNo(), t.getTaskName(), t.getTaskType(),
                                                t.getStatus(), t.getApprovalStatus(), t.getAltitude(),
                                                t.getStartTime() != null ? t.getStartTime().toString() : null,
                                                t.getEndTime() != null ? t.getEndTime().toString() : null)
                                ).collect(Collectors.toList());

                                return new UserTaskHistoryResponse(true, "查询成功", tasks.size(),
                                        (int) completed, (int) cancelled, taskInfos);
                            } catch (Exception e) {
                                log.error("查询用户历史任务失败", e);
                                return new UserTaskHistoryResponse(false, "查询失败: " + e.getMessage(), 0, 0, 0, Collections.emptyList());
                            }
                        })
                .description("查询当前登录用户的历史飞行任务，包括任务类型、状态、高度、时间等。无需传入userId，系统会自动使用当前用户身份。")
                .inputType(UserTaskHistoryRequest.class)
                .build();
    }

    /**
     * 查询政策法规 - 供AI解读相关政策
     */
    @Bean
    public ToolCallback getIndustryPolicies(IndustryPolicyMapper policyMapper) {
        return FunctionToolCallback
                .builder("getIndustryPolicies",
                        (PolicyRequest request) -> {
                            try {
                                IndustryPolicy query = new IndustryPolicy();
                                query.setIsPublished(1);
                                List<IndustryPolicy> policies = policyMapper.selectList(query);
                                if (policies == null || policies.isEmpty()) {
                                    return new PolicyResponse(true, "暂无政策数据", Collections.emptyList());
                                }
                                List<PolicyInfo> infos = policies.stream().limit(10).map(p ->
                                        new PolicyInfo(p.getId(), p.getTitle(), p.getPolicyType(),
                                                p.getIssuingAuthority(),
                                                p.getPublishDate() != null ? p.getPublishDate().toString() : null,
                                                p.getSummary(),
                                                p.getKeywords())
                                ).collect(Collectors.toList());
                                return new PolicyResponse(true, "查询成功", infos);
                            } catch (Exception e) {
                                log.error("查询政策法规失败", e);
                                return new PolicyResponse(false, "查询失败: " + e.getMessage(), Collections.emptyList());
                            }
                        })
                .description("查询无人机相关政策法规，包括政策标题、类型、发布机构、摘要等，用于为用户解读飞行政策")
                .inputType(PolicyRequest.class)
                .build();
    }

    // ============ 管理员端函数（均需管理员权限） ============

    @Bean
    public ToolCallback getPendingTasks(UavTaskMapper taskMapper, UavAircraftMapper aircraftMapper) {
        return FunctionToolCallback
                .builder("getPendingTasks",
                        (PendingTaskRequest request) -> {
                            try {
                                if (!isAdmin()) {
                                    return new PendingTaskResponse(false, "权限不足：仅管理员可查询待审批任务", Collections.emptyList(), 0);
                                }
                                UavTask query = new UavTask();
                                List<UavTask> allTasks = taskMapper.selectList(query);
                                if (allTasks == null) {
                                    return new PendingTaskResponse(true, "查询成功", Collections.emptyList(), 0);
                                }
                                List<UavTask> pendingTasks = allTasks.stream()
                                        .filter(t -> "PENDING".equals(t.getApprovalStatus()))
                                        .limit(20)
                                        .collect(Collectors.toList());

                                List<PendingTaskInfo> infos = pendingTasks.stream().map(t -> {
                                    UavAircraft ac = t.getAircraftId() != null ? aircraftMapper.selectById(t.getAircraftId()) : null;
                                    return new PendingTaskInfo(
                                            t.getId(), t.getTaskNo(), t.getTaskName(), t.getTaskType(),
                                            t.getAltitude(),
                                            t.getStartTime() != null ? t.getStartTime().toString() : null,
                                            t.getEndTime() != null ? t.getEndTime().toString() : null,
                                            t.getFlightMode(), t.getControlMode(), t.getActivityType(),
                                            t.getAerodromeInfo(), t.getProvince(), t.getDescription(),
                                            t.getCreatorId(),
                                            ac != null ? ac.getAircraftNo() : null,
                                            ac != null ? ac.getAircraftType() : null,
                                            ac != null ? ac.getMaxAltitude() : null,
                                            ac != null ? ac.getMaxSpeed() : null,
                                            ac != null ? ac.getApprovalStatus() : null,
                                            t.getPilotName(), t.getPilotPhone()
                                    );
                                }).collect(Collectors.toList());

                                return new PendingTaskResponse(true, "查询成功", infos, pendingTasks.size());
                            } catch (Exception e) {
                                log.error("获取待审批任务失败", e);
                                return new PendingTaskResponse(false, "查询失败: " + e.getMessage(), Collections.emptyList(), 0);
                            }
                        })
                .description("获取当前待审批的飞行任务列表，包括任务详情、飞行器信息、飞手信息等，用于智能审批评估。仅管理员可调用。")
                .inputType(PendingTaskRequest.class)
                .build();
    }

    @Bean
    public ToolCallback getPendingAircraft(UavAircraftMapper aircraftMapper) {
        return FunctionToolCallback
                .builder("getPendingAircraft",
                        (PendingAircraftRequest request) -> {
                            try {
                                if (!isAdmin()) {
                                    return new PendingAircraftResponse(false, "权限不足：仅管理员可查询待审批飞行器", Collections.emptyList(), 0);
                                }
                                UavAircraft query = new UavAircraft();
                                List<UavAircraft> allAircraft = aircraftMapper.selectList(query);
                                if (allAircraft == null) {
                                    return new PendingAircraftResponse(true, "查询成功", Collections.emptyList(), 0);
                                }
                                List<UavAircraft> pendingList = allAircraft.stream()
                                        .filter(a -> "PENDING".equals(a.getApprovalStatus()))
                                        .limit(20)
                                        .collect(Collectors.toList());

                                List<PendingAircraftInfo> infos = pendingList.stream().map(a ->
                                        new PendingAircraftInfo(
                                                a.getId(), a.getAircraftNo(), a.getAircraftName(), a.getAircraftType(),
                                                a.getManufacturer(),
                                                a.getMaxLoad() != null ? a.getMaxLoad().doubleValue() : null,
                                                a.getMaxAltitude(), a.getMaxSpeed(), a.getMaxRange(), a.getBatteryLife(),
                                                a.getImageUrl() != null, a.getPilotName(), a.getPilotPhone(),
                                                a.getPilotIdCard(), a.getProvince()
                                        )
                                ).collect(Collectors.toList());

                                return new PendingAircraftResponse(true, "查询成功", infos, pendingList.size());
                            } catch (Exception e) {
                                log.error("获取待审批飞行器失败", e);
                                return new PendingAircraftResponse(false, "查询失败: " + e.getMessage(), Collections.emptyList(), 0);
                            }
                        })
                .description("获取当前待审批的飞行器列表，包括飞行器参数、飞手信息等，用于自动准入审核。仅管理员可调用。")
                .inputType(PendingAircraftRequest.class)
                .build();
    }

    @Bean
    public ToolCallback getRealtimePositions(AircraftRealtimePositionMapper positionMapper) {
        return FunctionToolCallback
                .builder("getRealtimePositions",
                        (RealtimePositionRequest request) -> {
                            try {
                                if (!isAdmin()) {
                                    return new RealtimePositionResponse(false, "权限不足：仅管理员可查询实时飞行数据", 0, Collections.emptyList());
                                }
                                LocalDateTime since = LocalDateTime.now().minusMinutes(5);
                                List<AircraftRealtimePosition> positions = positionMapper.selectOnlineAircraft(since);
                                if (positions == null || positions.isEmpty()) {
                                    return new RealtimePositionResponse(true, "当前无在线飞行器", 0, Collections.emptyList());
                                }
                                List<RealtimePositionInfo> infos = positions.stream().map(p ->
                                        new RealtimePositionInfo(
                                                p.getAircraftId(), p.getAircraftNo(), p.getAircraftName(),
                                                p.getLocationLat() != null ? p.getLocationLat().doubleValue() : null,
                                                p.getLocationLng() != null ? p.getLocationLng().doubleValue() : null,
                                                p.getLocationAltitude(), p.getCurrentSpeed(),
                                                p.getCurrentBattery(), p.getFlightStatus()
                                        )
                                ).collect(Collectors.toList());
                                return new RealtimePositionResponse(true, "查询成功", positions.size(), infos);
                            } catch (Exception e) {
                                log.error("获取实时飞行数据失败", e);
                                return new RealtimePositionResponse(false, "查询失败: " + e.getMessage(), 0, Collections.emptyList());
                            }
                        })
                .description("获取当前在线飞行器的实时位置和状态，包括经纬度、高度、速度等，用于冲突预测与解脱建议。仅管理员可调用。")
                .inputType(RealtimePositionRequest.class)
                .build();
    }

    @Bean
    public ToolCallback getAutoJudgeConfig(AdminAutoJudgeConfigMapper configMapper) {
        return FunctionToolCallback
                .builder("getAutoJudgeConfig",
                        (JudgeConfigRequest request) -> {
                            try {
                                if (!isAdmin()) {
                                    return new JudgeConfigResponse(false, "权限不足：仅管理员可查询判定策略", null, null, null);
                                }
                                AdminAutoJudgeConfig taskConfig = configMapper.selectByConfigType("TASK");
                                AdminAutoJudgeConfig aircraftConfig = configMapper.selectByConfigType("AIRCRAFT");
                                AdminAutoJudgeConfig warningConfig = configMapper.selectByConfigType("WARNING");

                                return new JudgeConfigResponse(true, "查询成功",
                                        taskConfig != null ? taskConfig.getConfigJson() : null,
                                        aircraftConfig != null ? aircraftConfig.getConfigJson() : null,
                                        warningConfig != null ? warningConfig.getConfigJson() : null);
                            } catch (Exception e) {
                                log.error("获取自动判定策略失败", e);
                                return new JudgeConfigResponse(false, "查询失败: " + e.getMessage(), null, null, null);
                            }
                        })
                .description("获取当前自动判定策略配置，包括任务审批策略、飞行器审批策略、预警策略等，用于AI理解审批规则。仅管理员可调用。")
                .inputType(JudgeConfigRequest.class)
                .build();
    }

    @Bean
    public ToolCallback getActiveWarnings(UavAutoWarningMapper warningMapper) {
        return FunctionToolCallback
                .builder("getActiveWarnings",
                        (ActiveWarningRequest request) -> {
                            try {
                                if (!isAdmin()) {
                                    return new ActiveWarningResponse(false, "权限不足：仅管理员可查询预警数据", 0, Collections.emptyList());
                                }
                                List<UavAutoWarning> warnings = warningMapper.selectByStatus("ACTIVE");
                                if (warnings == null || warnings.isEmpty()) {
                                    return new ActiveWarningResponse(true, "当前无活跃预警", 0, Collections.emptyList());
                                }
                                List<WarningInfo> infos = warnings.stream().limit(15).map(w ->
                                        new WarningInfo(w.getId(), w.getWarningType(), w.getWarningLevel(),
                                                w.getWarningTitle(), w.getAircraftNo(),
                                                w.getLocationLat() != null ? w.getLocationLat().doubleValue() : null,
                                                w.getLocationLng() != null ? w.getLocationLng().doubleValue() : null,
                                                w.getAltitude(), w.getWarningContent())
                                ).collect(Collectors.toList());
                                return new ActiveWarningResponse(true, "查询成功", warnings.size(), infos);
                            } catch (Exception e) {
                                log.error("获取活跃预警失败", e);
                                return new ActiveWarningResponse(false, "查询失败: " + e.getMessage(), 0, Collections.emptyList());
                            }
                        })
                .description("获取当前活跃的自动预警记录，包括预警类型、等级、飞行器信息等，用于风险评估和冲突预测。仅管理员可调用。")
                .inputType(ActiveWarningRequest.class)
                .build();
    }

    @Bean
    public ToolCallback getConcurrencyStats(UavTaskMapper taskMapper) {
        return FunctionToolCallback
                .builder("getConcurrencyStats",
                        (ConcurrencyRequest request) -> {
                            try {
                                if (!isAdmin()) {
                                    return new ConcurrencyResponse(false, "权限不足：仅管理员可查询并发统计",
                                            Collections.emptyList(), 0, 0, null);
                                }
                                LocalDateTime now = LocalDateTime.now();
                                LocalDateTime oneHourLater = now.plusHours(1);

                                double[][] hotspots = {
                                        {22.5431, 114.0579},
                                        {22.5461, 113.9455},
                                        {22.5300, 114.0800},
                                };

                                List<RegionConcurrency> regions = new ArrayList<>();
                                for (double[] spot : hotspots) {
                                    Long count = taskMapper.countSpatialConcurrentTasks(
                                            spot[0], spot[1], 5.0, now, oneHourLater, null);
                                    regions.add(new RegionConcurrency(
                                            String.format("(%.4f, %.4f)", spot[0], spot[1]),
                                            count != null ? count.intValue() : 0, 5.0));
                                }

                                LocalDateTime dayStart = now.toLocalDate().atStartOfDay();
                                Long todayFlights = taskMapper.countTodayFlights(dayStart, now);
                                Long todayDuration = taskMapper.sumTodayFlightDuration(dayStart, now);

                                return new ConcurrencyResponse(true, "查询成功",
                                        regions,
                                        todayFlights != null ? todayFlights.intValue() : 0,
                                        todayDuration != null ? todayDuration.intValue() : 0,
                                        now.toString());
                            } catch (Exception e) {
                                log.error("获取并发统计失败", e);
                                return new ConcurrencyResponse(false, "查询失败: " + e.getMessage(),
                                        Collections.emptyList(), 0, 0, null);
                            }
                        })
                .description("获取指定区域当前和近期的并发任务统计，用于动态调整并发容量和安全半径。仅管理员可调用。")
                .inputType(ConcurrencyRequest.class)
                .build();
    }

    // ============ 聚合 ToolCallback 数组 Bean ============

    @Bean("userToolCallbacks")
    public ToolCallback[] userToolCallbacks(
            ToolCallback getCurrentUserInfo,
            ToolCallback getUserAircraft,
            ToolCallback getUserTaskHistory,
            ToolCallback getCurrentWeather,
            ToolCallback getAvailableAirspace,
            ToolCallback getNoFlyZones,
            ToolCallback getIndustryPolicies) {
        return new ToolCallback[]{
                getCurrentUserInfo, getUserAircraft, getUserTaskHistory,
                getCurrentWeather, getAvailableAirspace, getNoFlyZones, getIndustryPolicies
        };
    }

    @Bean("adminToolCallbacks")
    public ToolCallback[] adminToolCallbacks(
            ToolCallback getPendingTasks,
            ToolCallback getPendingAircraft,
            ToolCallback getRealtimePositions,
            ToolCallback getAutoJudgeConfig,
            ToolCallback getActiveWarnings,
            ToolCallback getConcurrencyStats) {
        return new ToolCallback[]{
                getPendingTasks, getPendingAircraft, getRealtimePositions,
                getAutoJudgeConfig, getActiveWarnings, getConcurrencyStats
        };
    }

    // ============ 辅助方法 ============

    private String evaluateFlightWeather(WeatherData weather) {
        List<String> warnings = new ArrayList<>();
        List<String> goodConditions = new ArrayList<>();

        // 风速判断
        if (weather.getWindSpeed() != null) {
            double ws = weather.getWindSpeed().doubleValue();
            if (ws > 10.7) {
                warnings.add(String.format("风速%.1fm/s超过5级，不适合飞行", ws));
            } else if (ws > 8.0) {
                warnings.add(String.format("风速%.1fm/s接近5级，需谨慎飞行", ws));
            } else {
                goodConditions.add(String.format("风速%.1fm/s，适宜飞行", ws));
            }
        }

        // 能见度判断
        if (weather.getVisibility() != null) {
            double vis = weather.getVisibility().doubleValue();
            if (vis < 3.0) {
                warnings.add(String.format("能见度%.1fkm低于3km安全标准，不适合飞行", vis));
            } else if (vis < 5.0) {
                warnings.add(String.format("能见度%.1fkm偏低，需谨慎飞行", vis));
            } else {
                goodConditions.add(String.format("能见度%.1fkm，适宜飞行", vis));
            }
        }

        // 天气状况判断
        String condition = weather.getWeatherCondition();
        if (condition != null) {
            if ("THUNDERSTORM".equals(condition) || "HEAVY_RAIN".equals(condition) || "SNOW".equals(condition)) {
                warnings.add("当前天气为" + condition + "，严禁飞行");
            } else if ("RAIN".equals(condition) || "FOG".equals(condition)) {
                warnings.add("当前天气为" + condition + "，不建议飞行");
            } else {
                goodConditions.add("天气状况良好");
            }
        }

        // 降水判断
        if (weather.getPrecipitation() != null && weather.getPrecipitation().doubleValue() > 0) {
            warnings.add(String.format("当前降水量%.1fmm，需注意", weather.getPrecipitation().doubleValue()));
        }

        // 温度判断
        if (weather.getTemperature() != null) {
            double temp = weather.getTemperature().doubleValue();
            if (temp < -20 || temp > 50) {
                warnings.add(String.format("温度%.1f°C超出无人机安全运行范围", temp));
            } else {
                goodConditions.add(String.format("温度%.1f°C，在安全范围内", temp));
            }
        }

        StringBuilder sb = new StringBuilder();
        if (!warnings.isEmpty()) {
            sb.append("⚠️ 飞行风险提示：").append(String.join("；", warnings));
        }
        if (!goodConditions.isEmpty()) {
            if (!sb.isEmpty()) sb.append("。");
            sb.append("✅ 有利条件：").append(String.join("；", goodConditions));
        }
        if (warnings.isEmpty()) {
            sb.append("。综合评估：当前气象条件适合无人机飞行");
        } else {
            sb.append("。综合评估：当前气象条件不建议飞行");
        }
        return sb.toString();
    }

    // ============ 请求/响应 Record 类 ============

    // --- 用户身份信息 ---
    public record UserInfoRequest() {}

    public record UserInfoResponse(
            boolean success, String message,
            String realName, String phone, String userType,
            String province, Long userId
    ) {}

    // --- 天气 ---
    public record WeatherRequest(
            @JsonProperty(required = false) @JsonPropertyDescription("气象站名称（可选，默认查询所有站点最新数据") String stationName
    ) {}

    public record WeatherResponse(
            boolean success, String message,
            Double temperature, Double humidity, Double windSpeed,
            Integer windDirection, Double visibility,
            String weatherCondition, Double precipitation,
            String stationName, String flightAdvice
    ) {}

    // --- 用户飞行器 ---
    public record UserAircraftRequest(
            @JsonProperty(required = false) @JsonPropertyDescription("用户ID（已废弃，系统自动使用当前登录用户）") Long userId
    ) {}

    public record UserAircraftResponse(
            boolean success, String message, List<AircraftInfo> aircrafts
    ) {}

    public record AircraftInfo(
            Long id, String aircraftNo, String aircraftName, String aircraftType,
            Integer status, String approvalStatus,
            Integer maxAltitude, Integer maxSpeed, Integer batteryLife, Double maxLoad
    ) {}

    // --- 可用空域 ---
    public record AirspaceRequest(
            @JsonProperty(required = false) @JsonPropertyDescription("空域类型过滤（可选）：OPEN-开放区, RESTRICTED-限制区") String type
    ) {}

    public record AirspaceResponse(
            boolean success, String message, List<AirspaceInfo> airspaces
    ) {}

    public record AirspaceInfo(
            Long id, String name, String type,
            Integer minAltitude, Integer maxAltitude,
            String shapeType, String description
    ) {}

    // --- 禁飞区 ---
    public record NoFlyZoneRequest(
            @JsonProperty(required = false) @JsonPropertyDescription("是否只查询当前生效的禁飞区") Boolean activeOnly
    ) {}

    public record NoFlyZoneResponse(
            boolean success, String message, List<NoFlyZoneInfo> zones
    ) {}

    public record NoFlyZoneInfo(
            Long id, String name, String reason,
            String startTime, String endTime, String description
    ) {}

    // --- 用户历史任务 ---
    public record UserTaskHistoryRequest(
            @JsonProperty(required = false) @JsonPropertyDescription("用户ID（已废弃，系统自动使用当前登录用户）") Long userId
    ) {}

    public record UserTaskHistoryResponse(
            boolean success, String message,
            int totalTasks, int completedTasks, int cancelledTasks,
            List<TaskInfo> tasks
    ) {}

    public record TaskInfo(
            Long id, String taskNo, String taskName, String taskType,
            String status, String approvalStatus, Integer altitude,
            String startTime, String endTime
    ) {}

    // --- 政策法规 ---
    public record PolicyRequest(
            @JsonProperty(required = false) @JsonPropertyDescription("政策类型过滤（可选）：NATIONAL-国家级, PROVINCIAL-省级, CITY-市级") String policyType
    ) {}

    public record PolicyResponse(
            boolean success, String message, List<PolicyInfo> policies
    ) {}

    public record PolicyInfo(
            Long id, String title, String policyType,
            String issuingAuthority, String publishDate,
            String summary, String keywords
    ) {}

    // --- 待审批任务（管理员） ---
    public record PendingTaskRequest(
            @JsonProperty(required = false) @JsonPropertyDescription("省份过滤（可选）") String province
    ) {}

    public record PendingTaskResponse(
            boolean success, String message, List<PendingTaskInfo> tasks, int totalPending
    ) {}

    public record PendingTaskInfo(
            Long id, String taskNo, String taskName, String taskType,
            Integer altitude, String startTime, String endTime,
            String flightMode, String controlMode, String activityType,
            String aerodromeInfo, String province, String description,
            Long creatorId,
            String aircraftNo, String aircraftType,
            Integer aircraftMaxAltitude, Integer aircraftMaxSpeed,
            String aircraftApprovalStatus,
            String pilotName, String pilotPhone
    ) {}

    // --- 待审批飞行器（管理员） ---
    public record PendingAircraftRequest(
            @JsonProperty(required = false) @JsonPropertyDescription("省份过滤（可选）") String province
    ) {}

    public record PendingAircraftResponse(
            boolean success, String message, List<PendingAircraftInfo> aircrafts, int totalPending
    ) {}

    public record PendingAircraftInfo(
            Long id, String aircraftNo, String aircraftName, String aircraftType,
            String manufacturer, Double maxLoad,
            Integer maxAltitude, Integer maxSpeed, Integer maxRange, Integer batteryLife,
            boolean hasImage, String pilotName, String pilotPhone,
            String pilotIdCard, String province
    ) {}

    // --- 实时位置（管理员） ---
    public record RealtimePositionRequest(
            @JsonProperty(required = false) @JsonPropertyDescription("是否包含所有飞行器（默认只返回在线的）") Boolean includeAll
    ) {}

    public record RealtimePositionResponse(
            boolean success, String message, int onlineCount,
            List<RealtimePositionInfo> positions
    ) {}

    public record RealtimePositionInfo(
            Long aircraftId, String aircraftNo, String aircraftName,
            Double latitude, Double longitude,
            Integer altitude, Double speed,
            Integer battery, String flightStatus
    ) {}

    // --- 自动判定策略（管理员） ---
    public record JudgeConfigRequest(
            @JsonProperty(required = false) @JsonPropertyDescription("配置类型（可选）：TASK, AIRCRAFT, WARNING") String configType
    ) {}

    public record JudgeConfigResponse(
            boolean success, String message,
            String taskConfig, String aircraftConfig, String warningConfig
    ) {}

    // --- 活跃预警（管理员） ---
    public record ActiveWarningRequest(
            @JsonProperty(required = false) @JsonPropertyDescription("预警等级过滤（可选）：LOW, MEDIUM, HIGH, CRITICAL") String level
    ) {}

    public record ActiveWarningResponse(
            boolean success, String message, int totalCount,
            List<WarningInfo> warnings
    ) {}

    public record WarningInfo(
            Long id, String warningType, String warningLevel,
            String warningTitle, String aircraftNo,
            Double latitude, Double longitude,
            Integer altitude, String content
    ) {}

    // --- 并发统计（管理员） ---
    public record ConcurrencyRequest(
            @JsonProperty(required = false) @JsonPropertyDescription("区域中心纬度") Double lat,
            @JsonProperty(required = false) @JsonPropertyDescription("区域中心经度") Double lng,
            @JsonProperty(required = false) @JsonPropertyDescription("查询半径(km)") Double radiusKm
    ) {}

    public record ConcurrencyResponse(
            boolean success, String message,
            List<RegionConcurrency> regions,
            int todayFlights, int todayDurationMinutes,
            String queryTime
    ) {}

    public record RegionConcurrency(
            String center, int concurrentCount, double radiusKm
    ) {}
}
