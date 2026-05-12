package com.csu.cityuavdtcs.service.impl;

import com.csu.cityuavdtcs.entity.*;
import com.csu.cityuavdtcs.mapper.AircraftRealtimePositionMapper;
import com.csu.cityuavdtcs.mapper.AirspaceMapper;
import com.csu.cityuavdtcs.mapper.FlightLogMapper;
import com.csu.cityuavdtcs.mapper.StatisticsDataMapper;
import com.csu.cityuavdtcs.mapper.SysOperationLogMapper;
import com.csu.cityuavdtcs.mapper.SysUserMapper;
import com.csu.cityuavdtcs.mapper.UavAircraftMapper;
import com.csu.cityuavdtcs.mapper.UavAutoWarningMapper;
import com.csu.cityuavdtcs.mapper.UavTaskMapper;
import com.csu.cityuavdtcs.mapper.UavViolationRecordMapper;
import com.csu.cityuavdtcs.mapper.ViolationPenaltyNoticeMapper;
import com.csu.cityuavdtcs.service.AircraftRealtimePositionService;
import com.csu.cityuavdtcs.service.StatisticsService;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

@Service
public class StatisticsServiceImpl implements StatisticsService {

    private static final Logger log = LoggerFactory.getLogger(StatisticsServiceImpl.class);

    private final StatisticsDataMapper statisticsMapper;
    private final UavTaskMapper taskMapper;
    private final SysOperationLogMapper operationLogMapper;
    private final FlightLogMapper flightLogMapper;
    private final SysUserMapper userMapper;
    private final UavAircraftMapper aircraftMapper;
    private final UavViolationRecordMapper violationMapper;
    private final ViolationPenaltyNoticeMapper penaltyNoticeMapper;
    private final AircraftRealtimePositionMapper positionMapper;
    private final AirspaceMapper airspaceMapper;
    private final UavAutoWarningMapper autoWarningMapper;
    private final AircraftRealtimePositionService realtimePositionService;

    // 缓存：当天已完成任务数（30分钟更新一次）
    private final AtomicLong cachedCompletedTaskCount = new AtomicLong(0);
    // 缓存：当天违规记录数（30分钟更新一次）
    private final AtomicLong cachedAbnormalCount = new AtomicLong(0);
    // 缓存日期，用于判断是否需要重置
    private volatile LocalDate cachedDate = null;

    public StatisticsServiceImpl(StatisticsDataMapper statisticsMapper, UavTaskMapper taskMapper,
                                 SysOperationLogMapper operationLogMapper, FlightLogMapper flightLogMapper,
                                 SysUserMapper userMapper, UavAircraftMapper aircraftMapper,
                                 UavViolationRecordMapper violationMapper,
                                 ViolationPenaltyNoticeMapper penaltyNoticeMapper,
                                 AircraftRealtimePositionMapper positionMapper,
                                 AirspaceMapper airspaceMapper,
                                 UavAutoWarningMapper autoWarningMapper,
                                 AircraftRealtimePositionService realtimePositionService) {
        this.statisticsMapper = statisticsMapper;
        this.taskMapper = taskMapper;
        this.operationLogMapper = operationLogMapper;
        this.flightLogMapper = flightLogMapper;
        this.userMapper = userMapper;
        this.aircraftMapper = aircraftMapper;
        this.violationMapper = violationMapper;
        this.penaltyNoticeMapper = penaltyNoticeMapper;
        this.positionMapper = positionMapper;
        this.airspaceMapper = airspaceMapper;
        this.autoWarningMapper = autoWarningMapper;
        this.realtimePositionService = realtimePositionService;
    }

    /**
     * 定时任务：每30分钟统计当天已完成任务数和违规数
     */
    @Scheduled(cron = "0 */30 * * * ?")
    public void refreshDailyStatistics() {
        try {
            LocalDate today = LocalDate.now();
            LocalDateTime todayStart = today.atStartOfDay();
            LocalDateTime todayEnd = todayStart.plusDays(1);

            // 统计当天已完成的任务数
            Long completedToday = taskMapper.countCompletedToday(todayStart, todayEnd, null);
            cachedCompletedTaskCount.set(completedToday != null ? completedToday : 0);

            // 统计当天违规记录数
            Long abnormalCount = violationMapper.countByTimeRange(todayStart, todayEnd, null);
            cachedAbnormalCount.set(abnormalCount != null ? abnormalCount : 0);

            cachedDate = today;

            log.info("定时统计完成 - 当天已完成任务数: {}, 违规记录数: {}", 
                    cachedCompletedTaskCount.get(), cachedAbnormalCount.get());
        } catch (Exception e) {
            log.error("定时统计任务执行失败", e);
        }
    }

    @Override
    public StatisticsData save(StatisticsData data) {
        StatisticsData exist = statisticsMapper.selectByDateAndUser(data.getStatDate(), data.getUserId());
        if (exist != null) {
            data.setId(exist.getId());
            statisticsMapper.updateById(data);
            return statisticsMapper.selectById(exist.getId());
        }
        statisticsMapper.insert(data);
        return data;
    }

    @Override
    public StatisticsData getByDateAndUser(LocalDate date, Long userId) {
        return statisticsMapper.selectByDateAndUser(date, userId);
    }

    @Override
    public StatisticsData getByDateAndEnterprise(LocalDate date, Long enterpriseId) {
        return statisticsMapper.selectByDateAndEnterprise(date, enterpriseId);
    }

    @Override
    public List<StatisticsData> getByUserId(Long userId) {
        return statisticsMapper.selectByUserId(userId);
    }

    @Override
    public List<StatisticsData> getByEnterpriseId(Long enterpriseId) {
        return statisticsMapper.selectByEnterpriseId(enterpriseId);
    }

    @Override
    public List<StatisticsData> getByDateRange(LocalDate startDate, LocalDate endDate) {
        return statisticsMapper.selectByDateRange(startDate, endDate);
    }

    @Override
    public Map<String, Object> getDashboardData(Long userId, Integer userType) {
        Map<String, Object> data = new HashMap<>();

        // 1. Tasks
        List<UavTask> allTasks;
        if (userType == 3) {
            allTasks = taskMapper.selectList(new UavTask());
        } else {
            allTasks = taskMapper.selectByCreatorId(userId);
        }

        long totalTasks = allTasks.size();
        long completedTasks = allTasks.stream().filter(t -> "COMPLETED".equals(t.getStatus())).count();
        long pendingTasks = allTasks.stream().filter(t -> "PENDING".equals(t.getStatus())).count();
        long executingTasks = allTasks.stream().filter(t -> "EXECUTING".equals(t.getStatus())).count();

        data.put("totalTasks", totalTasks);
        data.put("completedTasks", completedTasks);
        data.put("pendingTasks", pendingTasks);
        data.put("executingTasks", executingTasks);
        data.put("completionRate", totalTasks > 0 ? new BigDecimal(completedTasks * 100.0 / totalTasks).setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO);

        // 2. Flight Duration & Distance
        FlightLog flightLogQuery = new FlightLog();
        if (userType != 3) {
            flightLogQuery.setPilotId(userId);
        }
        List<FlightLog> flightLogs = flightLogMapper.selectList(flightLogQuery);
        long totalFlightDuration = flightLogs.stream().mapToLong(l -> l.getFlightDuration() != null ? l.getFlightDuration() : 0).sum();
        BigDecimal totalFlightDistance = flightLogs.stream()
                .map(l -> l.getFlightDistance() != null ? l.getFlightDistance() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        data.put("totalFlightDuration", totalFlightDuration); // seconds
        data.put("totalFlightDistance", totalFlightDistance);

        // 3. Recent Operation Logs
        // Pass userId if not admin (3), otherwise null to see all
        Long queryUserId = (userType != 3) ? userId : null;
        List<SysOperationLog> recentLogs = operationLogMapper.selectRecentLogs(queryUserId, 20);
        data.put("recentLogs", recentLogs);

        // 4. Admin Specific: Total Users and Total Aircraft
        if (userType == 3) {
            List<SysUser> allUsers = userMapper.selectList(new SysUser());
            data.put("totalUsers", allUsers.size());
            
            // Count by type
            long individualUsers = allUsers.stream().filter(u -> u.getUserType() == 1).count();
            long enterpriseUsers = allUsers.stream().filter(u -> u.getUserType() == 2).count();
            data.put("individualUsers", individualUsers);
            data.put("enterpriseUsers", enterpriseUsers);

            List<UavAircraft> allAircraft = aircraftMapper.selectList(new UavAircraft());
            data.put("totalAircraft", allAircraft.size());
            
            long activeAircraft = allAircraft.stream().filter(a -> a.getStatus() == 1).count();
            data.put("activeAircraft", activeAircraft);

            // Admin: Approved Today
            LocalDate todayDate = LocalDate.now();
            long approvedToday = allTasks.stream()
                    .filter(t -> t.getApproveTime() != null && t.getApproveTime().toLocalDate().equals(todayDate))
                    .count();
            data.put("approvedToday", approvedToday);
        }

        // 5. Trend Data (Last 7 Days)
        java.util.List<String> dates = new java.util.ArrayList<>();
        java.util.List<Long> taskTrend = new java.util.ArrayList<>();
        java.util.List<BigDecimal> flightTrend = new java.util.ArrayList<>();

        LocalDate today = LocalDate.now();
        for (int i = 6; i >= 0; i--) {
            LocalDate date = today.minusDays(i);
            dates.add(date.toString());

            // Filter tasks for this day
            long dayTasks = allTasks.stream()
                    .filter(t -> t.getCreateTime() != null && t.getCreateTime().toLocalDate().equals(date))
                    .count();
            taskTrend.add(dayTasks);

            // Filter flight logs for this day
            double dayDuration = flightLogs.stream()
                    .filter(l -> l.getStartTime() != null && l.getStartTime().toLocalDate().equals(date))
                    .mapToLong(l -> l.getFlightDuration() != null ? l.getFlightDuration() : 0)
                    .sum();
            // Convert to hours
            flightTrend.add(new BigDecimal(dayDuration / 3600.0).setScale(2, RoundingMode.HALF_UP));
        }

        data.put("trendDates", dates);
        data.put("taskTrend", taskTrend);
        data.put("flightTrend", flightTrend);

        return data;
    }

    @Override
    public List<Map<String, Object>> getTaskTypeStatistics(String period) {
        LocalDateTime startTime = null;
        LocalDateTime endTime = LocalDateTime.now();

        LocalDate today = LocalDate.now();
        
        switch (period) {
            case "day":
                startTime = today.atStartOfDay();
                break;
            case "month":
                startTime = today.withDayOfMonth(1).atStartOfDay();
                break;
            case "year":
                startTime = today.withDayOfYear(1).atStartOfDay();
                break;
            default:
                startTime = today.atStartOfDay();
        }

        return taskMapper.countByTaskType(startTime, endTime);
    }

    @Override
    public Map<String, Object> getMonitorStatistics() {
        Map<String, Object> data = new HashMap<>();

        try {
            LocalDateTime todayStart = LocalDate.now().atStartOfDay();
            LocalDateTime todayEnd = todayStart.plusDays(1);
            LocalDateTime now = LocalDateTime.now();

            // ========== 左边图框：飞行器比例统计（饼图） ==========
            List<UavAircraft> allAircraft = aircraftMapper.selectList(new UavAircraft());

            // 1. 在册飞行器数量
            long totalRegistered = allAircraft.size();

            // 2. 待执行计划数（今天已审批但未开始的任务）
            Long pendingCount = taskMapper.countPendingTasks(todayStart, todayEnd);
            long pendingTasks = pendingCount != null ? pendingCount : 0;

            // 3. 今日飞行中（从实时位置表查询最近30秒有更新的飞行器）
            LocalDateTime onlineThreshold = now.minusSeconds(30);
            Long actualCount = positionMapper.countOnlineAircraft(onlineThreshold);
            long flyingToday = actualCount != null ? actualCount : 0;

            // 4. 今日已完成飞行任务数（30分钟缓存）
            if (cachedDate == null || !cachedDate.equals(LocalDate.now())) {
                refreshDailyStatistics();
            }
            long completedToday = cachedCompletedTaskCount.get();

            // 5. 维护中（状态为3的飞行器）
            long maintenanceCount = allAircraft.stream().filter(a -> a.getStatus() != null && a.getStatus() == 3).count();

            // 6. 故障（状态为0的飞行器）
            long faultCount = allAircraft.stream().filter(a -> a.getStatus() != null && a.getStatus() == 0).count();

            // 7. 正常待命（状态为1但不在飞行中的飞行器）
            long standbyCount = allAircraft.stream()
                    .filter(a -> a.getStatus() != null && a.getStatus() == 1)
                    .filter(a -> {
                        // 排除飞行中的飞行器（需要通过实时位置判断）
                        try {
                            Long aircraftOnline = positionMapper.countOnlineAircraftByAircraftId(onlineThreshold, a.getId());
                            return aircraftOnline == null || aircraftOnline == 0;
                        } catch (Exception e) {
                            return true;
                        }
                    })
                    .count();

            data.put("totalRegistered", totalRegistered);
            data.put("pendingTasks", pendingTasks);
            data.put("flyingToday", flyingToday);
            data.put("completedToday", completedToday);
            data.put("maintenanceCount", maintenanceCount);
            data.put("faultCount", faultCount);
            data.put("standbyCount", standbyCount);

            // ========== 上方统计：今日运行态势 ==========

            // 今日飞行次数（已完成任务数）
            data.put("completedTaskCount", completedToday);

            // 待处理任务数（待审核任务数 + 待审核飞行器数）
            Long pendingApprovalTaskCount = taskMapper.countPendingApproval();
            Long pendingAircraftApprovalCount = aircraftMapper.countPendingApproval();
            long pendingTaskTotal = (pendingApprovalTaskCount != null ? pendingApprovalTaskCount : 0) + 
                                   (pendingAircraftApprovalCount != null ? pendingAircraftApprovalCount : 0);
            data.put("pendingTaskCount", pendingTaskTotal);
            log.info("待处理任务统计 - 待审核任务: {}, 待审核飞行器: {}, 总计: {}", 
                pendingApprovalTaskCount, pendingAircraftApprovalCount, pendingTaskTotal);

            // ========== 下方：异常和违规统计 ==========

            // 今日异常飞行器数量（实时查询待处理的违规记录数）
            Long abnormalCount = violationMapper.countPending(null);
            data.put("abnormalAircraftCount", abnormalCount != null ? abnormalCount : 0);

            // 获取监控面板需要的违规记录：所有未处理的 + 今天已处理的
            List<UavViolationRecord> allViolations = violationMapper.selectForMonitor(todayStart, todayEnd);
            log.info("查询到违规记录数量: {}", allViolations != null ? allViolations.size() : 0);
            data.put("abnormalAircraftList", allViolations != null ? allViolations : List.of());

            // 统计今日发生的违规总数（分母）和今日已处理数量（分子）
            Long todayTotalCount = violationMapper.countTodayTotal(todayStart, todayEnd);
            Long todayProcessedCount = violationMapper.countTodayProcessed(todayStart, todayEnd);
            log.info("今日违规统计 - 总数: {}, 已处理: {}", todayTotalCount, todayProcessedCount);
            data.put("totalViolationCount", todayTotalCount != null ? todayTotalCount : 0);
            data.put("processedViolationCount", todayProcessedCount != null ? todayProcessedCount : 0);

            // 按违规类型统计
            List<Map<String, Object>> violationStats = violationMapper.countByViolationType(todayStart, todayEnd);
            data.put("violationTypeStats", violationStats);

            // 按处罚类型统计（大屏处罚联动）
            List<Map<String, Object>> penaltyTypeStats = penaltyNoticeMapper.countByPenaltyType(todayStart, todayEnd);
            data.put("penaltyTypeStats", penaltyTypeStats);

            // 最近处罚公告（滚动展示）
            List<ViolationPenaltyNotice> latestPenaltyNotices = penaltyNoticeMapper.selectLatestPublished(8);
            data.put("latestPenaltyNotices", latestPenaltyNotices != null ? latestPenaltyNotices : List.of());
        } catch (Exception e) {
            log.error("获取监控统计数据失败", e);
            // 返回空数据而不是抛出异常
            data.put("totalRegistered", 0);
            data.put("pendingTasks", 0);
            data.put("flyingToday", 0);
            data.put("completedToday", 0);
            data.put("maintenanceCount", 0);
            data.put("faultCount", 0);
            data.put("standbyCount", 0);
            data.put("completedTaskCount", 0);
            data.put("todayFlightDuration", 0);
            data.put("abnormalAircraftCount", 0);
            data.put("abnormalAircraftList", List.of());
            data.put("processedViolationCount", 0);
            data.put("totalViolationCount", 0);
            data.put("violationTypeStats", List.of());
            data.put("penaltyTypeStats", List.of());
            data.put("latestPenaltyNotices", List.of());
        }

        return data;
    }

    @Override
    public Map<String, Object> getTodayStatistics() {
        Map<String, Object> result = new HashMap<>();
        try {
            LocalDateTime todayStart = LocalDate.now().atStartOfDay();
            LocalDateTime todayEnd = todayStart.plusDays(1);

            Long flightCount = taskMapper.countTodayFlights(todayStart, todayEnd);
            Long totalFlightTime = taskMapper.sumTodayFlightDuration(todayStart, todayEnd);

            result.put("flightCount", flightCount != null ? flightCount : 0);
            result.put("totalFlightTime", totalFlightTime != null ? totalFlightTime : 0);
        } catch (Exception e) {
            log.error("获取今日统计数据失败: {}", e.getMessage());
            result.put("flightCount", 0);
            result.put("totalFlightTime", 0);
        }
        return result;
    }

    @Override
    public List<Map<String, Object>> getAirspaceStatistics() {
        List<Map<String, Object>> result = new java.util.ArrayList<>();
        try {
            // 查询所有启用的空域
            List<Airspace> allAirspaces = airspaceMapper.selectEnabled();

            // 按类型分组统计
            Map<String, List<Airspace>> byType = allAirspaces.stream()
                    .collect(Collectors.groupingBy(a -> a.getAirspaceType() != null ? a.getAirspaceType() : "UNKNOWN"));

            // 复用实时位置检测逻辑（查询最近30秒内的数据）
            Map<String, Object> realtimeData = realtimePositionService.getLatestPositionsDetectAnomalies();
            List<Map<String, Object>> normalAircraft = (List<Map<String, Object>>) realtimeData.get("normalAircraft");
            List<Map<String, Object>> abnormalAircraft = (List<Map<String, Object>>) realtimeData.get("abnormalAircraft");
            
            // 合并所有飞行器（正常+异常）
            List<Map<String, Object>> allAircraft = new java.util.ArrayList<>();
            if (normalAircraft != null) allAircraft.addAll(normalAircraft);
            if (abnormalAircraft != null) allAircraft.addAll(abnormalAircraft);

            // 按类型构建统计数据
            String[] types = {"OPEN", "RESTRICTED", "CONTROLLED", "PROHIBITED"};
            String[] typeNames = {"适飞区", "限制区", "管制区", "禁飞区"};

            for (int i = 0; i < types.length; i++) {
                Map<String, Object> item = new HashMap<>();
                List<Airspace> typeList = byType.getOrDefault(types[i], List.of());
                
                // 计算该类型空域的总面积（平方米）
                double totalArea = 0;
                for (Airspace airspace : typeList) {
                    double area = calculateAirspaceArea(airspace);
                    totalArea += area;
                }

                // 计算该类型空域中所有飞行器占用的总面积
                // 每个飞行器占用半径100m的圆面积 = π * 100^2 = 31415.93 m²
                final double AIRCRAFT_AREA = Math.PI * 100 * 100;
                double occupiedArea = 0;
                
                // 统计飞行器数量
                int aircraftCount = 0;
                if (allAircraft != null && !allAircraft.isEmpty()) {
                    for (Map<String, Object> aircraft : allAircraft) {
                        Double lat = aircraft.get("latitude") != null ? ((Number) aircraft.get("latitude")).doubleValue() : null;
                        Double lng = aircraft.get("longitude") != null ? ((Number) aircraft.get("longitude")).doubleValue() : null;
                        Double alt = aircraft.get("altitude") != null ? ((Number) aircraft.get("altitude")).doubleValue() : null;
                        
                        if (lat == null || lng == null || alt == null) {
                            continue;
                        }
                        
                        // 检查飞行器是否在该类型空域中
                        boolean inAirspace = false;
                        for (Airspace airspace : typeList) {
                            if (isPointInAirspace(lat, lng, alt, airspace)) {
                                inAirspace = true;
                                break;
                            }
                        }
                        
                        if (inAirspace) {
                            aircraftCount++;
                            occupiedArea += AIRCRAFT_AREA;
                        }
                    }
                }
                
                // 计算使用率 = (占用总面积 / 空域总面积) * 100%
                // 只有当有飞行器且总面积大于0时才计算使用率
                double utilization = 0.0;
                if (totalArea > 0 && aircraftCount > 0) {
                    utilization = Math.min(occupiedArea * 100.0 / totalArea, 100.0);
                }
                
                // 日志输出调试信息
                log.info("空域类型: {}, 空域数: {}, 总面积: {}m², 飞行器数: {}, 占用面积: {}m², 使用率: {}%",
                    typeNames[i], typeList.size(), String.format("%.2f", totalArea), 
                    aircraftCount, String.format("%.2f", occupiedArea), 
                    String.format("%.1f", utilization));

                item.put("type", types[i]);
                item.put("typeName", typeNames[i]);
                item.put("total", typeList.size()); // 空域数量
                item.put("aircraftCount", aircraftCount); // 飞行器数量
                item.put("utilization", new BigDecimal(utilization).setScale(1, RoundingMode.HALF_UP)); // 使用率

                result.add(item);
            }
        } catch (Exception e) {
            log.error("获取空域统计数据失败", e);
        }
        return result;
    }

    /**
     * 判断点是否在空域内（独立方法，不依赖AircraftRealtimePosition对象）
     */
    private boolean isPointInAirspace(double lat, double lng, double alt, Airspace airspace) {
        // 检查高度范围
        if (airspace.getMinAltitude() != null && alt < airspace.getMinAltitude()) {
            return false;
        }
        if (airspace.getMaxAltitude() != null && alt > airspace.getMaxAltitude()) {
            return false;
        }

        // 检查是否在空域多边形内
        if (airspace.getBoundaryPolygon() == null || airspace.getBoundaryPolygon().isEmpty()) {
            return false;
        }

        try {
            // 解析GeoJSON边界
            com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
            com.fasterxml.jackson.databind.JsonNode boundaryNode = mapper.readTree(airspace.getBoundaryPolygon());
            
            // 提取多边形坐标
            java.util.List<double[]> polygon = extractPolygonCoordinates(boundaryNode);
            if (polygon == null || polygon.isEmpty()) {
                return false;
            }
            
            return isPointInPolygon(lat, lng, polygon);
        } catch (Exception e) {
            log.error("解析空域边界失败", e);
            return false;
        }
    }

    /**
     * 计算空域面积（平方米）
     */
    private double calculateAirspaceArea(Airspace airspace) {
        try {
            if (airspace.getBoundaryPolygon() == null || airspace.getBoundaryPolygon().isEmpty()) {
                return 0;
            }

            // 解析GeoJSON边界
            com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
            com.fasterxml.jackson.databind.JsonNode boundaryNode = mapper.readTree(airspace.getBoundaryPolygon());

            // 提取多边形坐标
            java.util.List<double[]> polygon = extractPolygonCoordinates(boundaryNode);
            if (polygon == null || polygon.isEmpty()) {
                return 0;
            }

            // 使用Shoelace公式计算多边形面积（平方米）
            return calculatePolygonAreaSqMeters(polygon);
        } catch (Exception e) {
            log.error("计算空域面积失败", e);
            return 0;
        }
    }

    /**
     * 使用Shoelace公式计算多边形面积（平方米）
     * 假设地球为平面，适合小范围区域
     */
    private double calculatePolygonAreaSqMeters(java.util.List<double[]> polygon) {
        if (polygon.size() < 3) {
            return 0;
        }

        // 转换为笛卡尔坐标（米）
        double[] x = new double[polygon.size()];
        double[] y = new double[polygon.size()];
        
        // 使用第一个点作为参考点
        double refLat = polygon.get(0)[1];
        double refLng = polygon.get(0)[0];
        
        for (int i = 0; i < polygon.size(); i++) {
            double lat = polygon.get(i)[1];
            double lng = polygon.get(i)[0];
            
            // 1度纬度约等于111319米
            // 1度经度约等于111319 * cos(纬度)米
            x[i] = (lng - refLng) * 111319.9 * Math.cos(Math.toRadians(lat));
            y[i] = (lat - refLat) * 111319.9;
        }

        // Shoelace公式
        double area = 0;
        int n = polygon.size();
        for (int i = 0; i < n; i++) {
            int j = (i + 1) % n;
            area += x[i] * y[j];
            area -= x[j] * y[i];
        }

        return Math.abs(area) / 2.0;
    }

    /**
     * 判断飞行器是否在空域内
     */
    private boolean isAircraftInAirspace(AircraftRealtimePosition pos, Airspace airspace) {
        // 检查高度范围
        double altitude = pos.getLocationAltitude() != null ? pos.getLocationAltitude().doubleValue() : 0;
        if (airspace.getMinAltitude() != null && altitude < airspace.getMinAltitude()) {
            return false;
        }
        if (airspace.getMaxAltitude() != null && altitude > airspace.getMaxAltitude()) {
            return false;
        }

        // 检查是否在空域多边形内
        if (airspace.getBoundaryPolygon() == null || airspace.getBoundaryPolygon().isEmpty()) {
            return false;
        }

        try {
            // 解析GeoJSON边界
            com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
            com.fasterxml.jackson.databind.JsonNode boundaryNode = mapper.readTree(airspace.getBoundaryPolygon());
            
            // 提取多边形坐标
            java.util.List<double[]> polygon = extractPolygonCoordinates(boundaryNode);
            if (polygon == null || polygon.isEmpty()) {
                return false;
            }
            
            double lat = pos.getLocationLat() != null ? pos.getLocationLat().doubleValue() : 0;
            double lng = pos.getLocationLng() != null ? pos.getLocationLng().doubleValue() : 0;
            return isPointInPolygon(lat, lng, polygon);
        } catch (Exception e) {
            log.error("解析空域边界失败", e);
            return false;
        }
    }

    /**
     * 从GeoJSON中提取多边形坐标
     */
    private java.util.List<double[]> extractPolygonCoordinates(com.fasterxml.jackson.databind.JsonNode boundaryNode) {
        try {
            String type = boundaryNode.has("type") ? boundaryNode.get("type").asText() : "";
            
            if ("Polygon".equals(type)) {
                com.fasterxml.jackson.databind.JsonNode coordinates = boundaryNode.get("coordinates");
                if (coordinates != null && coordinates.isArray() && coordinates.size() > 0) {
                    java.util.List<double[]> polygon = new java.util.ArrayList<>();
                    com.fasterxml.jackson.databind.JsonNode ring = coordinates.get(0);
                    for (com.fasterxml.jackson.databind.JsonNode coord : ring) {
                        double lng = coord.get(0).asDouble();
                        double lat = coord.get(1).asDouble();
                        polygon.add(new double[]{lng, lat});
                    }
                    return polygon;
                }
            } else if ("MultiPolygon".equals(type)) {
                com.fasterxml.jackson.databind.JsonNode coordinates = boundaryNode.get("coordinates");
                if (coordinates != null && coordinates.isArray() && coordinates.size() > 0) {
                    // 返回第一个多边形的坐标
                    com.fasterxml.jackson.databind.JsonNode ring = coordinates.get(0).get(0);
                    java.util.List<double[]> polygon = new java.util.ArrayList<>();
                    for (com.fasterxml.jackson.databind.JsonNode coord : ring) {
                        double lng = coord.get(0).asDouble();
                        double lat = coord.get(1).asDouble();
                        polygon.add(new double[]{lng, lat});
                    }
                    return polygon;
                }
            }
        } catch (Exception e) {
            log.error("提取多边形坐标失败", e);
        }
        return null;
    }

    /**
     * 判断点是否在多边形内（射线法）
     */
    private boolean isPointInPolygon(double lat, double lng, java.util.List<double[]> polygon) {
        int n = polygon.size();
        boolean inside = false;
        
        for (int i = 0, j = n - 1; i < n; j = i++) {
            double xi = polygon.get(i)[1]; // lat
            double yi = polygon.get(i)[0]; // lng
            double xj = polygon.get(j)[1]; // lat
            double yj = polygon.get(j)[0]; // lng
            
            if (((xi > lat) != (xj > lat)) &&
                (lng < (yj - yi) * (lat - xi) / (xj - xi) + yi)) {
                inside = !inside;
            }
        }
        
        return inside;
    }

    @Override
    public Map<String, Object> getTaskStatusStatistics(String period) {
        Map<String, Object> data = new HashMap<>();
        try {
            LocalDateTime endTime = LocalDateTime.now();
            LocalDate today = LocalDate.now();

            LocalDateTime startTime;
            switch (period) {
                case "month": startTime = today.withDayOfMonth(1).atStartOfDay(); break;
                case "year":  startTime = today.withDayOfYear(1).atStartOfDay(); break;
                default:      startTime = today.atStartOfDay();
            }
            final LocalDateTime finalStartTime = startTime;

            // 查询时间段内的所有任务
            List<UavTask> allTasks = taskMapper.selectList(new UavTask());
            List<UavTask> filteredTasks = allTasks.stream()
                    .filter(t -> t.getStartTime() != null && !t.getStartTime().isBefore(finalStartTime) && !t.getStartTime().isAfter(endTime))
                    .collect(Collectors.toList());

            long totalTasks = filteredTasks.size();
            long completedTasks = filteredTasks.stream().filter(t -> "COMPLETED".equals(t.getStatus())).count();
            long executingTasks = filteredTasks.stream().filter(t -> "EXECUTING".equals(t.getStatus())).count();
            long pendingTasks = filteredTasks.stream().filter(t -> "PENDING".equals(t.getStatus())).count();
            long cancelledTasks = filteredTasks.stream().filter(t -> "CANCELLED".equals(t.getStatus())).count();

            data.put("totalTasks", totalTasks);
            data.put("completedTasks", completedTasks);
            data.put("executingTasks", executingTasks);
            data.put("pendingTasks", pendingTasks);
            data.put("cancelledTasks", cancelledTasks);

            // 构建近7天趋势数据
            java.util.List<String> dates = new java.util.ArrayList<>();
            java.util.List<Long> taskCounts = new java.util.ArrayList<>();

            for (int i = 6; i >= 0; i--) {
                LocalDate date = today.minusDays(i);
                dates.add(date.toString());
                long dayCount = allTasks.stream()
                        .filter(t -> t.getStartTime() != null && t.getStartTime().toLocalDate().equals(date))
                        .count();
                taskCounts.add(dayCount);
            }
            data.put("trendDates", dates);
            data.put("trendCounts", taskCounts);

        } catch (Exception e) {
            log.error("获取任务状态统计失败", e);
            data.put("totalTasks", 0);
            data.put("completedTasks", 0);
            data.put("executingTasks", 0);
            data.put("pendingTasks", 0);
            data.put("cancelledTasks", 0);
            data.put("trendDates", List.of());
            data.put("trendCounts", List.of());
        }
        return data;
    }

    @Override
    public Map<String, Object> getOverviewStatistics() {
        Map<String, Object> result = new HashMap<>();
        LocalDate today = LocalDate.now();
        LocalDateTime todayStart = today.atStartOfDay();
        LocalDateTime todayEnd = todayStart.plusDays(1);

        try {
            // ========== 1. 任务统计 ==========
            List<UavTask> allTasks = taskMapper.selectList(new UavTask());
            long totalTasks = allTasks.size();
            long completedTasks = allTasks.stream().filter(t -> "COMPLETED".equals(t.getStatus())).count();
            long pendingTasks = allTasks.stream().filter(t -> "PENDING".equals(t.getStatus())).count();
            long executingTasks = allTasks.stream().filter(t -> "EXECUTING".equals(t.getStatus())).count();
            long cancelledTasks = allTasks.stream().filter(t -> "CANCELLED".equals(t.getStatus())).count();
            long approvedTasks = allTasks.stream().filter(t -> "APPROVED".equals(t.getApprovalStatus())).count();
            long pendingApprovalTasks = allTasks.stream().filter(t -> "PENDING".equals(t.getApprovalStatus())).count();
            long rejectedTasks = allTasks.stream().filter(t -> "REJECTED".equals(t.getApprovalStatus())).count();
            long todayNewTasks = allTasks.stream()
                    .filter(t -> t.getCreateTime() != null && !t.getCreateTime().isBefore(todayStart) && t.getCreateTime().isBefore(todayEnd))
                    .count();

            Map<String, Long> taskTypeStats = allTasks.stream()
                    .filter(t -> t.getTaskType() != null)
                    .collect(Collectors.groupingBy(UavTask::getTaskType, Collectors.counting()));

            // 7天趋势
            java.util.List<String> trendDates = new java.util.ArrayList<>();
            java.util.List<Long> taskTrend = new java.util.ArrayList<>();
            java.util.List<Long> flightCountTrend = new java.util.ArrayList<>();
            java.util.List<Double> flightDurationTrend = new java.util.ArrayList<>();
            java.util.List<Long> violationTrend = new java.util.ArrayList<>();
            java.util.List<Long> userGrowthTrend = new java.util.ArrayList<>();

            for (int i = 6; i >= 0; i--) {
                LocalDate date = today.minusDays(i);
                trendDates.add(date.toString());
                taskTrend.add(allTasks.stream()
                        .filter(t -> t.getCreateTime() != null && t.getCreateTime().toLocalDate().equals(date))
                        .count());
            }

            Map<String, Object> taskData = new HashMap<>();
            taskData.put("total", totalTasks);
            taskData.put("today", todayNewTasks);
            taskData.put("completed", completedTasks);
            taskData.put("pending", pendingTasks);
            taskData.put("executing", executingTasks);
            taskData.put("cancelled", cancelledTasks);
            taskData.put("completionRate", totalTasks > 0 ? new BigDecimal(completedTasks * 100.0 / totalTasks).setScale(1, RoundingMode.HALF_UP) : BigDecimal.ZERO);
            taskData.put("byType", taskTypeStats);
            taskData.put("byStatus", Map.of("PENDING", pendingTasks, "EXECUTING", executingTasks, "COMPLETED", completedTasks, "CANCELLED", cancelledTasks));
            taskData.put("byApproval", Map.of("PENDING", pendingApprovalTasks, "APPROVED", approvedTasks, "REJECTED", rejectedTasks));
            taskData.put("trendDates", trendDates);
            taskData.put("trendCounts", taskTrend);
            result.put("tasks", taskData);

            // ========== 2. 飞行器统计 ==========
            List<UavAircraft> allAircraft = aircraftMapper.selectList(new UavAircraft());
            long totalAircraft = allAircraft.size();
            long normalAircraft = allAircraft.stream().filter(a -> a.getStatus() != null && a.getStatus() == 1).count();
            long faultAircraft = allAircraft.stream().filter(a -> a.getStatus() != null && a.getStatus() == 0).count();
            long flyingAircraft = allAircraft.stream().filter(a -> a.getStatus() != null && a.getStatus() == 2).count();
            long maintenanceAircraft = allAircraft.stream().filter(a -> a.getStatus() != null && a.getStatus() == 3).count();
            long approvedAircraft = allAircraft.stream().filter(a -> "APPROVED".equals(a.getApprovalStatus())).count();
            long pendingAircraft = allAircraft.stream().filter(a -> "PENDING".equals(a.getApprovalStatus())).count();

            Map<String, Long> aircraftTypeStats = allAircraft.stream()
                    .filter(a -> a.getAircraftType() != null)
                    .collect(Collectors.groupingBy(UavAircraft::getAircraftType, Collectors.counting()));

            Map<String, Object> aircraftData = new HashMap<>();
            aircraftData.put("total", totalAircraft);
            aircraftData.put("normal", normalAircraft);
            aircraftData.put("fault", faultAircraft);
            aircraftData.put("flying", flyingAircraft);
            aircraftData.put("maintenance", maintenanceAircraft);
            aircraftData.put("approved", approvedAircraft);
            aircraftData.put("pendingApproval", pendingAircraft);
            aircraftData.put("byType", aircraftTypeStats);
            result.put("aircraft", aircraftData);

            // ========== 3. 飞行数据统计 ==========
            List<FlightLog> allLogs = flightLogMapper.selectList(new FlightLog());
            long totalFlightDuration = allLogs.stream().mapToLong(l -> l.getFlightDuration() != null ? l.getFlightDuration() : 0).sum();
            BigDecimal totalFlightDistance = allLogs.stream()
                    .map(l -> l.getFlightDistance() != null ? l.getFlightDistance() : BigDecimal.ZERO)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            long totalFlightCount = allLogs.size();
            long todayFlightCount = allLogs.stream()
                    .filter(l -> l.getStartTime() != null && !l.getStartTime().isBefore(todayStart) && l.getStartTime().isBefore(todayEnd))
                    .count();
            long todayFlightDuration = allLogs.stream()
                    .filter(l -> l.getStartTime() != null && !l.getStartTime().isBefore(todayStart) && l.getStartTime().isBefore(todayEnd))
                    .mapToLong(l -> l.getFlightDuration() != null ? l.getFlightDuration() : 0).sum();

            // 补充飞行趋势（与任务趋势同周期）
            for (int i = 6; i >= 0; i--) {
                LocalDate date = today.minusDays(i);
                long dayCount = allLogs.stream()
                        .filter(l -> l.getStartTime() != null && l.getStartTime().toLocalDate().equals(date))
                        .count();
                double dayDuration = allLogs.stream()
                        .filter(l -> l.getStartTime() != null && l.getStartTime().toLocalDate().equals(date))
                        .mapToLong(l -> l.getFlightDuration() != null ? l.getFlightDuration() : 0)
                        .sum() / 3600.0;
                flightCountTrend.add(dayCount);
                flightDurationTrend.add(Math.round(dayDuration * 100.0) / 100.0);
            }

            Map<String, Object> flightData = new HashMap<>();
            flightData.put("totalDuration", totalFlightDuration);
            flightData.put("totalDistance", totalFlightDistance);
            flightData.put("totalCount", totalFlightCount);
            flightData.put("todayCount", todayFlightCount);
            flightData.put("todayDuration", todayFlightDuration);
            flightData.put("trendDates", trendDates);
            flightData.put("flightCountTrend", flightCountTrend);
            flightData.put("flightDurationTrend", flightDurationTrend);
            result.put("flights", flightData);

            // ========== 4. 用户统计 ==========
            List<SysUser> allUsers = userMapper.selectList(new SysUser());
            long totalUsers = allUsers.size();
            long individualUsers = allUsers.stream().filter(u -> u.getUserType() != null && u.getUserType() == 1).count();
            long enterpriseUsers = allUsers.stream().filter(u -> u.getUserType() != null && u.getUserType() == 2).count();
            long adminUsers = allUsers.stream().filter(u -> u.getUserType() != null && u.getUserType() == 3).count();
            long todayNewUsers = allUsers.stream()
                    .filter(u -> u.getCreateTime() != null && !u.getCreateTime().isBefore(todayStart) && u.getCreateTime().isBefore(todayEnd))
                    .count();

            // 补充用户增长趋势
            for (int i = 6; i >= 0; i--) {
                LocalDate date = today.minusDays(i);
                userGrowthTrend.add(allUsers.stream()
                        .filter(u -> u.getCreateTime() != null && u.getCreateTime().toLocalDate().equals(date))
                        .count());
            }

            Map<String, Object> userData = new HashMap<>();
            userData.put("total", totalUsers);
            userData.put("individual", individualUsers);
            userData.put("enterprise", enterpriseUsers);
            userData.put("admin", adminUsers);
            userData.put("today", todayNewUsers);
            userData.put("trendDates", trendDates);
            userData.put("growthTrend", userGrowthTrend);
            result.put("users", userData);

            // ========== 5. 空域统计 ==========
            List<Airspace> allAirspaces = airspaceMapper.selectEnabled();
            long totalAirspaces = allAirspaces.size();
            Map<String, Long> airspaceTypeStats = allAirspaces.stream()
                    .filter(a -> a.getAirspaceType() != null)
                    .collect(Collectors.groupingBy(Airspace::getAirspaceType, Collectors.counting()));

            Map<String, Object> airspaceData = new HashMap<>();
            airspaceData.put("total", totalAirspaces);
            airspaceData.put("byType", airspaceTypeStats);
            result.put("airspace", airspaceData);

            // ========== 6. 违规记录统计 ==========
            List<UavViolationRecord> allViolations = violationMapper.selectList(new UavViolationRecord());
            long totalViolations = allViolations.size();
            long pendingViolations = allViolations.stream().filter(v -> "PENDING".equals(v.getStatus())).count();
            long resolvedViolations = allViolations.stream().filter(v -> "RESOLVED".equals(v.getStatus())).count();
            long blackFlyCount = allViolations.stream().filter(v -> v.getIsBlackFly() != null && v.getIsBlackFly() == 1).count();
            long todayViolations = allViolations.stream()
                    .filter(v -> v.getViolationTime() != null && !v.getViolationTime().isBefore(todayStart) && v.getViolationTime().isBefore(todayEnd))
                    .count();

            Map<String, Long> violationTypeStats = allViolations.stream()
                    .filter(v -> v.getViolationType() != null)
                    .collect(Collectors.groupingBy(UavViolationRecord::getViolationType, Collectors.counting()));
            Map<String, Long> violationSeverityStats = allViolations.stream()
                    .filter(v -> v.getSeverity() != null)
                    .collect(Collectors.groupingBy(UavViolationRecord::getSeverity, Collectors.counting()));

            // 补充违规趋势
            for (int i = 6; i >= 0; i--) {
                LocalDate date = today.minusDays(i);
                violationTrend.add(allViolations.stream()
                        .filter(v -> v.getViolationTime() != null && v.getViolationTime().toLocalDate().equals(date))
                        .count());
            }

            Map<String, Object> violationData = new HashMap<>();
            violationData.put("total", totalViolations);
            violationData.put("pending", pendingViolations);
            violationData.put("resolved", resolvedViolations);
            violationData.put("blackFly", blackFlyCount);
            violationData.put("today", todayViolations);
            violationData.put("byType", violationTypeStats);
            violationData.put("bySeverity", violationSeverityStats);
            violationData.put("trendDates", trendDates);
            violationData.put("trendCounts", violationTrend);
            result.put("violations", violationData);

            // ========== 7. 自动预警统计 ==========
            List<UavAutoWarning> allWarnings = autoWarningMapper.selectPage(0, 10000, null, null, null);
            long totalWarnings = allWarnings.size();
            long activeWarnings = allWarnings.stream().filter(w -> "ACTIVE".equals(w.getStatus())).count();
            long resolvedWarnings = allWarnings.stream().filter(w -> "RESOLVED".equals(w.getStatus())).count();
            long handlingWarnings = allWarnings.stream().filter(w -> "HANDLING".equals(w.getStatus())).count();

            Map<String, Long> warningTypeStats = allWarnings.stream()
                    .filter(w -> w.getWarningType() != null)
                    .collect(Collectors.groupingBy(UavAutoWarning::getWarningType, Collectors.counting()));
            Map<String, Long> warningLevelStats = allWarnings.stream()
                    .filter(w -> w.getWarningLevel() != null)
                    .collect(Collectors.groupingBy(UavAutoWarning::getWarningLevel, Collectors.counting()));
            Map<String, Long> warningStatusStats = allWarnings.stream()
                    .filter(w -> w.getStatus() != null)
                    .collect(Collectors.groupingBy(UavAutoWarning::getStatus, Collectors.counting()));

            Map<String, Object> warningData = new HashMap<>();
            warningData.put("total", totalWarnings);
            warningData.put("active", activeWarnings);
            warningData.put("handling", handlingWarnings);
            warningData.put("resolved", resolvedWarnings);
            warningData.put("byType", warningTypeStats);
            warningData.put("byLevel", warningLevelStats);
            warningData.put("byStatus", warningStatusStats);
            result.put("warnings", warningData);

            // ========== 9. 最近操作日志 ==========
            List<SysOperationLog> recentLogs = operationLogMapper.selectRecentLogs(null, 20);
            result.put("recentLogs", recentLogs);

        } catch (Exception e) {
            log.error("获取综合统计数据失败", e);
            Map<String, Object> emptyMap = Map.of();
            List<Object> emptyList = List.of();
            result.put("tasks", buildMap("total", 0, "today", 0, "completed", 0, "pending", 0, "executing", 0, "cancelled", 0, "completionRate", BigDecimal.ZERO, "byType", emptyMap, "byStatus", emptyMap, "byApproval", emptyMap, "trendDates", emptyList, "trendCounts", emptyList));
            result.put("aircraft", Map.of("total", 0, "normal", 0, "fault", 0, "flying", 0, "maintenance", 0, "approved", 0, "pendingApproval", 0, "byType", emptyMap));
            result.put("flights", Map.of("totalDuration", 0L, "totalDistance", BigDecimal.ZERO, "totalCount", 0L, "todayCount", 0L, "todayDuration", 0L, "trendDates", emptyList, "flightCountTrend", emptyList, "flightDurationTrend", emptyList));
            result.put("users", Map.of("total", 0, "individual", 0, "enterprise", 0, "admin", 0, "today", 0, "trendDates", emptyList, "growthTrend", emptyList));
            result.put("airspace", Map.of("total", 0, "byType", emptyMap));
            result.put("violations", Map.of("total", 0, "pending", 0, "resolved", 0, "blackFly", 0, "today", 0, "byType", emptyMap, "bySeverity", emptyMap, "trendDates", emptyList, "trendCounts", emptyList));
            result.put("warnings", Map.of("total", 0, "active", 0, "handling", 0, "resolved", 0, "byType", emptyMap, "byLevel", emptyMap, "byStatus", emptyMap));
            result.put("recentLogs", emptyList);
        }

        return result;
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> buildMap(Object... kvPairs) {
        Map<String, Object> map = new HashMap<>();
        for (int i = 0; i < kvPairs.length; i += 2) {
            map.put((String) kvPairs[i], kvPairs[i + 1]);
        }
        return map;
    }

    @Override
    public void exportStatistics(HttpServletResponse response, String format, String dataTypes, String startDate, String endDate) throws Exception {
        // 解析数据类型
        java.util.Set<String> selectedTypes = new java.util.HashSet<>();
        if (dataTypes != null && !dataTypes.isEmpty()) {
            String[] types = dataTypes.split(",");
            for (String type : types) {
                selectedTypes.add(type.trim());
            }
        }

        if (selectedTypes.isEmpty()) {
            throw new RuntimeException("请至少选择一种数据类型");
        }

        // 解析时间范围
        LocalDate start = null;
        LocalDate end = null;
        if (startDate != null && !startDate.isEmpty()) {
            start = LocalDate.parse(startDate);
        }
        if (endDate != null && !endDate.isEmpty()) {
            end = LocalDate.parse(endDate);
        }

        // 根据格式导出
        if ("csv".equalsIgnoreCase(format)) {
            exportToCSV(response, selectedTypes, start, end);
        } else {
            // 默认导出Excel
            exportToExcel(response, selectedTypes, start, end);
        }
    }

    private void exportToExcel(HttpServletResponse response, java.util.Set<String> selectedTypes, LocalDate startDate, LocalDate endDate) throws Exception {
        org.apache.poi.ss.usermodel.Workbook workbook = new org.apache.poi.xssf.usermodel.XSSFWorkbook();

        try {
            // 标题行样式
            org.apache.poi.ss.usermodel.CellStyle titleStyle = workbook.createCellStyle();
            org.apache.poi.ss.usermodel.Font titleFont = workbook.createFont();
            titleFont.setBold(true);
            titleFont.setFontHeightInPoints((short) 14);
            titleStyle.setFont(titleFont);
            titleStyle.setAlignment(org.apache.poi.ss.usermodel.HorizontalAlignment.CENTER);

            // 表头样式
            org.apache.poi.ss.usermodel.CellStyle headerStyle = workbook.createCellStyle();
            headerStyle.setFillForegroundColor(org.apache.poi.ss.usermodel.IndexedColors.LIGHT_BLUE.getIndex());
            headerStyle.setFillPattern(org.apache.poi.ss.usermodel.FillPatternType.SOLID_FOREGROUND);
            headerStyle.setBorderTop(org.apache.poi.ss.usermodel.BorderStyle.THIN);
            headerStyle.setBorderBottom(org.apache.poi.ss.usermodel.BorderStyle.THIN);
            headerStyle.setBorderLeft(org.apache.poi.ss.usermodel.BorderStyle.THIN);
            headerStyle.setBorderRight(org.apache.poi.ss.usermodel.BorderStyle.THIN);
            headerStyle.setAlignment(org.apache.poi.ss.usermodel.HorizontalAlignment.CENTER);
            headerStyle.setVerticalAlignment(org.apache.poi.ss.usermodel.VerticalAlignment.CENTER);
            org.apache.poi.ss.usermodel.Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerFont.setColor(org.apache.poi.ss.usermodel.IndexedColors.WHITE.getIndex());
            headerStyle.setFont(headerFont);

            // 数据样式
            org.apache.poi.ss.usermodel.CellStyle dataStyle = workbook.createCellStyle();
            dataStyle.setBorderTop(org.apache.poi.ss.usermodel.BorderStyle.THIN);
            dataStyle.setBorderBottom(org.apache.poi.ss.usermodel.BorderStyle.THIN);
            dataStyle.setBorderLeft(org.apache.poi.ss.usermodel.BorderStyle.THIN);
            dataStyle.setBorderRight(org.apache.poi.ss.usermodel.BorderStyle.THIN);
            dataStyle.setAlignment(org.apache.poi.ss.usermodel.HorizontalAlignment.LEFT);
            dataStyle.setVerticalAlignment(org.apache.poi.ss.usermodel.VerticalAlignment.CENTER);

            int sheetIndex = 0;

            // 1. 任务数据
            if (selectedTypes.contains("tasks")) {
                createTasksSheet(workbook, sheetIndex++, titleStyle, headerStyle, dataStyle, startDate, endDate);
            }

            // 2. 飞行器数据
            if (selectedTypes.contains("aircraft")) {
                createAircraftSheet(workbook, sheetIndex++, titleStyle, headerStyle, dataStyle, startDate, endDate);
            }

            // 3. 飞行数据
            if (selectedTypes.contains("flights")) {
                createFlightsSheet(workbook, sheetIndex++, titleStyle, headerStyle, dataStyle, startDate, endDate);
            }

            // 4. 违规记录
            if (selectedTypes.contains("violations")) {
                createViolationsSheet(workbook, sheetIndex++, titleStyle, headerStyle, dataStyle, startDate, endDate);
            }

            // 5. 预警记录
            if (selectedTypes.contains("warnings")) {
                createWarningsSheet(workbook, sheetIndex++, titleStyle, headerStyle, dataStyle, startDate, endDate);
            }

            // 6. 空域数据
            if (selectedTypes.contains("airspace")) {
                createAirspaceSheet(workbook, sheetIndex++, titleStyle, headerStyle, dataStyle, startDate, endDate);
            }

            // 7. 用户数据
            if (selectedTypes.contains("users")) {
                createUsersSheet(workbook, sheetIndex++, titleStyle, headerStyle, dataStyle, startDate, endDate);
            }

            // 设置响应头
            response.reset();
            response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            response.setCharacterEncoding("UTF-8");

            java.time.format.DateTimeFormatter dtf = java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd");
            String dateStr = startDate != null && endDate != null
                ? startDate.format(dtf) + "_" + endDate.format(dtf)
                : java.time.LocalDate.now().format(dtf);
            String fileName = "统计数据_" + dateStr + ".xlsx";
            String encodedFileName = java.net.URLEncoder.encode(fileName, "UTF-8").replaceAll("\\+", "%20");
            response.setHeader("Content-Disposition", "attachment; filename*=UTF-8''" + encodedFileName);

            // 写入输出流
            java.io.OutputStream out = response.getOutputStream();
            workbook.write(out);
            out.flush();
            out.close();
        } finally {
            workbook.close();
        }
    }

    private void createTasksSheet(org.apache.poi.ss.usermodel.Workbook workbook, int index,
                                  org.apache.poi.ss.usermodel.CellStyle titleStyle,
                                  org.apache.poi.ss.usermodel.CellStyle headerStyle,
                                  org.apache.poi.ss.usermodel.CellStyle dataStyle,
                                  LocalDate startDate, LocalDate endDate) {
        org.apache.poi.ss.usermodel.Sheet sheet = workbook.createSheet("任务数据");

        // 标题
        org.apache.poi.ss.usermodel.Row titleRow = sheet.createRow(0);
        org.apache.poi.ss.usermodel.Cell titleCell = titleRow.createCell(0);
        String title = "任务统计数据";
        if (startDate != null && endDate != null) {
            title += " (" + startDate + " 至 " + endDate + ")";
        }
        titleCell.setCellValue(title);
        titleCell.setCellStyle(titleStyle);
        sheet.addMergedRegion(new org.apache.poi.ss.util.CellRangeAddress(0, 0, 0, 9));

        // 表头
        org.apache.poi.ss.usermodel.Row headerRow = sheet.createRow(1);
        String[] headers = {"任务编号", "任务名称", "任务类型", "状态", "审批状态", "创建时间", "执行开始时间", "执行结束时间", "飞行器", "操作员"};
        for (int i = 0; i < headers.length; i++) {
            org.apache.poi.ss.usermodel.Cell cell = headerRow.createCell(i);
            cell.setCellValue(headers[i]);
            cell.setCellStyle(headerStyle);
        }

        // 数据
        List<UavTask> tasks = taskMapper.selectList(new UavTask());
        if (startDate != null || endDate != null) {
            tasks = tasks.stream()
                .filter(t -> {
                    if (t.getCreateTime() == null) return false;
                    boolean match = true;
                    if (startDate != null && t.getCreateTime().toLocalDate().isBefore(startDate)) match = false;
                    if (endDate != null && t.getCreateTime().toLocalDate().isAfter(endDate)) match = false;
                    return match;
                })
                .collect(Collectors.toList());
        }

        java.time.format.DateTimeFormatter dtf = java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        for (int i = 0; i < tasks.size(); i++) {
            UavTask task = tasks.get(i);
            org.apache.poi.ss.usermodel.Row row = sheet.createRow(i + 2);
            createCell(row, 0, task.getTaskNo(), dataStyle);
            createCell(row, 1, task.getTaskName(), dataStyle);
            createCell(row, 2, task.getTaskType(), dataStyle);
            createCell(row, 3, task.getStatus(), dataStyle);
            createCell(row, 4, task.getApprovalStatus(), dataStyle);
            createCell(row, 5, task.getCreateTime() != null ? task.getCreateTime().format(dtf) : "-", dataStyle);
            createCell(row, 6, task.getStartTime() != null ? task.getStartTime().format(dtf) : "-", dataStyle);
            createCell(row, 7, task.getEndTime() != null ? task.getEndTime().format(dtf) : "-", dataStyle);
            createCell(row, 8, task.getAircraftId(), dataStyle);
            createCell(row, 9, task.getCreatorId(), dataStyle);
        }

        autoSizeColumns(sheet, headers.length);
    }

    private void createAircraftSheet(org.apache.poi.ss.usermodel.Workbook workbook, int index,
                                     org.apache.poi.ss.usermodel.CellStyle titleStyle,
                                     org.apache.poi.ss.usermodel.CellStyle headerStyle,
                                     org.apache.poi.ss.usermodel.CellStyle dataStyle,
                                     LocalDate startDate, LocalDate endDate) {
        org.apache.poi.ss.usermodel.Sheet sheet = workbook.createSheet("飞行器数据");

        org.apache.poi.ss.usermodel.Row titleRow = sheet.createRow(0);
        org.apache.poi.ss.usermodel.Cell titleCell = titleRow.createCell(0);
        titleCell.setCellValue("飞行器统计数据");
        titleCell.setCellStyle(titleStyle);
        sheet.addMergedRegion(new org.apache.poi.ss.util.CellRangeAddress(0, 0, 0, 7));

        org.apache.poi.ss.usermodel.Row headerRow = sheet.createRow(1);
        String[] headers = {"飞行器ID", "名称", "型号", "类型", "状态", "审批状态", "注册时间", "所属企业"};
        for (int i = 0; i < headers.length; i++) {
            org.apache.poi.ss.usermodel.Cell cell = headerRow.createCell(i);
            cell.setCellValue(headers[i]);
            cell.setCellStyle(headerStyle);
        }

        List<UavAircraft> aircraft = aircraftMapper.selectList(new UavAircraft());
        java.time.format.DateTimeFormatter dtf = java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        for (int i = 0; i < aircraft.size(); i++) {
            UavAircraft a = aircraft.get(i);
            org.apache.poi.ss.usermodel.Row row = sheet.createRow(i + 2);
            createCell(row, 0, a.getId(), dataStyle);
            createCell(row, 1, a.getAircraftName(), dataStyle);
            createCell(row, 2, a.getAircraftNo(), dataStyle);
            createCell(row, 3, a.getAircraftType(), dataStyle);
            createCell(row, 4, getStatusText(a.getStatus()), dataStyle);
            createCell(row, 5, a.getApprovalStatus(), dataStyle);
            createCell(row, 6, a.getCreateTime() != null ? a.getCreateTime().format(dtf) : "-", dataStyle);
            createCell(row, 7, a.getOwnerId(), dataStyle);
        }

        autoSizeColumns(sheet, headers.length);
    }

    private void createFlightsSheet(org.apache.poi.ss.usermodel.Workbook workbook, int index,
                                    org.apache.poi.ss.usermodel.CellStyle titleStyle,
                                    org.apache.poi.ss.usermodel.CellStyle headerStyle,
                                    org.apache.poi.ss.usermodel.CellStyle dataStyle,
                                    LocalDate startDate, LocalDate endDate) {
        org.apache.poi.ss.usermodel.Sheet sheet = workbook.createSheet("飞行数据");

        org.apache.poi.ss.usermodel.Row titleRow = sheet.createRow(0);
        org.apache.poi.ss.usermodel.Cell titleCell = titleRow.createCell(0);
        titleCell.setCellValue("飞行日志统计数据");
        titleCell.setCellStyle(titleStyle);
        sheet.addMergedRegion(new org.apache.poi.ss.util.CellRangeAddress(0, 0, 0, 10));

        org.apache.poi.ss.usermodel.Row headerRow = sheet.createRow(1);
        String[] headers = {"飞行ID", "任务ID", "起飞时间", "降落时间", "飞行时长(秒)", "飞行距离(km)", "最大高度(m)", "平均速度(km/h)", "电池使用率(%)", "状态", "备注"};
        for (int i = 0; i < headers.length; i++) {
            org.apache.poi.ss.usermodel.Cell cell = headerRow.createCell(i);
            cell.setCellValue(headers[i]);
            cell.setCellStyle(headerStyle);
        }

        List<FlightLog> logs = flightLogMapper.selectList(new FlightLog());
        if (startDate != null || endDate != null) {
            logs = logs.stream()
                .filter(l -> {
                    if (l.getStartTime() == null) return false;
                    boolean match = true;
                    if (startDate != null && l.getStartTime().toLocalDate().isBefore(startDate)) match = false;
                    if (endDate != null && l.getStartTime().toLocalDate().isAfter(endDate)) match = false;
                    return match;
                })
                .collect(Collectors.toList());
        }

        java.time.format.DateTimeFormatter dtf = java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        for (int i = 0; i < logs.size(); i++) {
            FlightLog log = logs.get(i);
            org.apache.poi.ss.usermodel.Row row = sheet.createRow(i + 2);
            createCell(row, 0, log.getId(), dataStyle);
            createCell(row, 1, log.getTaskId(), dataStyle);
            createCell(row, 2, log.getStartTime() != null ? log.getStartTime().format(dtf) : "-", dataStyle);
            createCell(row, 3, log.getEndTime() != null ? log.getEndTime().format(dtf) : "-", dataStyle);
            createCell(row, 4, log.getFlightDuration(), dataStyle);
            createCell(row, 5, log.getFlightDistance(), dataStyle);
            createCell(row, 6, log.getMaxAltitude(), dataStyle);
            createCell(row, 7, log.getAvgSpeed(), dataStyle);
            createCell(row, 8, log.getBatteryUsage(), dataStyle);
            createCell(row, 9, log.getStatus(), dataStyle);
            createCell(row, 10, log.getRemarks(), dataStyle);
        }

        autoSizeColumns(sheet, headers.length);
    }

    private void createViolationsSheet(org.apache.poi.ss.usermodel.Workbook workbook, int index,
                                       org.apache.poi.ss.usermodel.CellStyle titleStyle,
                                       org.apache.poi.ss.usermodel.CellStyle headerStyle,
                                       org.apache.poi.ss.usermodel.CellStyle dataStyle,
                                       LocalDate startDate, LocalDate endDate) {
        org.apache.poi.ss.usermodel.Sheet sheet = workbook.createSheet("违规记录");

        org.apache.poi.ss.usermodel.Row titleRow = sheet.createRow(0);
        org.apache.poi.ss.usermodel.Cell titleCell = titleRow.createCell(0);
        titleCell.setCellValue("违规记录统计数据");
        titleCell.setCellStyle(titleStyle);
        sheet.addMergedRegion(new org.apache.poi.ss.util.CellRangeAddress(0, 0, 0, 9));

        org.apache.poi.ss.usermodel.Row headerRow = sheet.createRow(1);
        String[] headers = {"违规ID", "违规类型", "严重程度", "违规时间", "飞行器ID", "任务ID", "是否黑飞", "状态", "处理备注"};
        for (int i = 0; i < headers.length; i++) {
            org.apache.poi.ss.usermodel.Cell cell = headerRow.createCell(i);
            cell.setCellValue(headers[i]);
            cell.setCellStyle(headerStyle);
        }

        List<UavViolationRecord> violations = violationMapper.selectList(new UavViolationRecord());
        if (startDate != null || endDate != null) {
            violations = violations.stream()
                .filter(v -> {
                    if (v.getViolationTime() == null) return false;
                    boolean match = true;
                    if (startDate != null && v.getViolationTime().toLocalDate().isBefore(startDate)) match = false;
                    if (endDate != null && v.getViolationTime().toLocalDate().isAfter(endDate)) match = false;
                    return match;
                })
                .collect(Collectors.toList());
        }

        java.time.format.DateTimeFormatter dtf = java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        for (int i = 0; i < violations.size(); i++) {
            UavViolationRecord v = violations.get(i);
            org.apache.poi.ss.usermodel.Row row = sheet.createRow(i + 2);
            createCell(row, 0, v.getId(), dataStyle);
            createCell(row, 1, v.getViolationType(), dataStyle);
            createCell(row, 2, v.getSeverity(), dataStyle);
            createCell(row, 3, v.getViolationTime() != null ? v.getViolationTime().format(dtf) : "-", dataStyle);
            createCell(row, 4, v.getAircraftId(), dataStyle);
            createCell(row, 5, v.getTaskId(), dataStyle);
            createCell(row, 6, v.getIsBlackFly() != null && v.getIsBlackFly() == 1 ? "是" : "否", dataStyle);
            createCell(row, 7, v.getStatus(), dataStyle);
            createCell(row, 8, v.getHandleRemark(), dataStyle);
        }

        autoSizeColumns(sheet, headers.length);
    }

    private void createWarningsSheet(org.apache.poi.ss.usermodel.Workbook workbook, int index,
                                     org.apache.poi.ss.usermodel.CellStyle titleStyle,
                                     org.apache.poi.ss.usermodel.CellStyle headerStyle,
                                     org.apache.poi.ss.usermodel.CellStyle dataStyle,
                                     LocalDate startDate, LocalDate endDate) {
        org.apache.poi.ss.usermodel.Sheet sheet = workbook.createSheet("预警记录");

        org.apache.poi.ss.usermodel.Row titleRow = sheet.createRow(0);
        org.apache.poi.ss.usermodel.Cell titleCell = titleRow.createCell(0);
        titleCell.setCellValue("自动预警统计数据");
        titleCell.setCellStyle(titleStyle);
        sheet.addMergedRegion(new org.apache.poi.ss.util.CellRangeAddress(0, 0, 0, 8));

        org.apache.poi.ss.usermodel.Row headerRow = sheet.createRow(1);
        String[] headers = {"预警ID", "预警类型", "预警级别", "预警时间", "飞行器ID", "位置", "状态", "处理时间", "处理结果"};
        for (int i = 0; i < headers.length; i++) {
            org.apache.poi.ss.usermodel.Cell cell = headerRow.createCell(i);
            cell.setCellValue(headers[i]);
            cell.setCellStyle(headerStyle);
        }

        List<UavAutoWarning> warnings = autoWarningMapper.selectPage(0, 10000, null, null, null);
        if (startDate != null || endDate != null) {
            warnings = warnings.stream()
                .filter(w -> {
                    if (w.getCreateTime() == null) return false;
                    boolean match = true;
                    if (startDate != null && w.getCreateTime().toLocalDate().isBefore(startDate)) match = false;
                    if (endDate != null && w.getCreateTime().toLocalDate().isAfter(endDate)) match = false;
                    return match;
                })
                .collect(Collectors.toList());
        }

        java.time.format.DateTimeFormatter dtf = java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        for (int i = 0; i < warnings.size(); i++) {
            UavAutoWarning w = warnings.get(i);
            org.apache.poi.ss.usermodel.Row row = sheet.createRow(i + 2);
            createCell(row, 0, w.getId(), dataStyle);
            createCell(row, 1, w.getWarningType(), dataStyle);
            createCell(row, 2, w.getWarningLevel(), dataStyle);
            createCell(row, 3, w.getCreateTime() != null ? w.getCreateTime().format(dtf) : "-", dataStyle);
            createCell(row, 4, w.getAircraftId(), dataStyle);
            createCell(row, 5, String.format("%.6f, %.6f", w.getLocationLng(), w.getLocationLat()), dataStyle);
            createCell(row, 6, w.getStatus(), dataStyle);
            createCell(row, 7, w.getHandleTime() != null ? w.getHandleTime().format(dtf) : "-", dataStyle);
            createCell(row, 8, w.getHandleRemark(), dataStyle);
        }

        autoSizeColumns(sheet, headers.length);
    }

    private void createAirspaceSheet(org.apache.poi.ss.usermodel.Workbook workbook, int index,
                                     org.apache.poi.ss.usermodel.CellStyle titleStyle,
                                     org.apache.poi.ss.usermodel.CellStyle headerStyle,
                                     org.apache.poi.ss.usermodel.CellStyle dataStyle,
                                     LocalDate startDate, LocalDate endDate) {
        org.apache.poi.ss.usermodel.Sheet sheet = workbook.createSheet("空域数据");

        org.apache.poi.ss.usermodel.Row titleRow = sheet.createRow(0);
        org.apache.poi.ss.usermodel.Cell titleCell = titleRow.createCell(0);
        titleCell.setCellValue("空域统计数据");
        titleCell.setCellStyle(titleStyle);
        sheet.addMergedRegion(new org.apache.poi.ss.util.CellRangeAddress(0, 0, 0, 7));

        org.apache.poi.ss.usermodel.Row headerRow = sheet.createRow(1);
        String[] headers = {"空域ID", "空域名称", "空域类型", "形状类型", "最小高度(m)", "最大高度(m)", "状态", "描述"};
        for (int i = 0; i < headers.length; i++) {
            org.apache.poi.ss.usermodel.Cell cell = headerRow.createCell(i);
            cell.setCellValue(headers[i]);
            cell.setCellStyle(headerStyle);
        }

        List<Airspace> airspaces = airspaceMapper.selectEnabled();
        java.time.format.DateTimeFormatter dtf = java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        for (int i = 0; i < airspaces.size(); i++) {
            Airspace a = airspaces.get(i);
            org.apache.poi.ss.usermodel.Row row = sheet.createRow(i + 2);
            createCell(row, 0, a.getId(), dataStyle);
            createCell(row, 1, a.getAirspaceName(), dataStyle);
            createCell(row, 2, a.getAirspaceType(), dataStyle);
            createCell(row, 3, a.getShapeType(), dataStyle);
            createCell(row, 4, a.getMinAltitude(), dataStyle);
            createCell(row, 5, a.getMaxAltitude(), dataStyle);
            createCell(row, 6, a.getStatus(), dataStyle);
            createCell(row, 7, a.getDescription(), dataStyle);
        }

        autoSizeColumns(sheet, headers.length);
    }

    private void createUsersSheet(org.apache.poi.ss.usermodel.Workbook workbook, int index,
                                  org.apache.poi.ss.usermodel.CellStyle titleStyle,
                                  org.apache.poi.ss.usermodel.CellStyle headerStyle,
                                  org.apache.poi.ss.usermodel.CellStyle dataStyle,
                                  LocalDate startDate, LocalDate endDate) {
        org.apache.poi.ss.usermodel.Sheet sheet = workbook.createSheet("用户数据");

        org.apache.poi.ss.usermodel.Row titleRow = sheet.createRow(0);
        org.apache.poi.ss.usermodel.Cell titleCell = titleRow.createCell(0);
        titleCell.setCellValue("用户统计数据");
        titleCell.setCellStyle(titleStyle);
        sheet.addMergedRegion(new org.apache.poi.ss.util.CellRangeAddress(0, 0, 0, 7));

        org.apache.poi.ss.usermodel.Row headerRow = sheet.createRow(1);
        String[] headers = {"用户ID", "用户名", "真实姓名", "用户类型", "邮箱", "电话", "创建时间", "状态"};
        for (int i = 0; i < headers.length; i++) {
            org.apache.poi.ss.usermodel.Cell cell = headerRow.createCell(i);
            cell.setCellValue(headers[i]);
            cell.setCellStyle(headerStyle);
        }

        List<SysUser> users = userMapper.selectList(new SysUser());
        if (startDate != null || endDate != null) {
            users = users.stream()
                .filter(u -> {
                    if (u.getCreateTime() == null) return false;
                    boolean match = true;
                    if (startDate != null && u.getCreateTime().toLocalDate().isBefore(startDate)) match = false;
                    if (endDate != null && u.getCreateTime().toLocalDate().isAfter(endDate)) match = false;
                    return match;
                })
                .collect(Collectors.toList());
        }

        java.time.format.DateTimeFormatter dtf = java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        for (int i = 0; i < users.size(); i++) {
            SysUser u = users.get(i);
            org.apache.poi.ss.usermodel.Row row = sheet.createRow(i + 2);
            createCell(row, 0, u.getId(), dataStyle);
            createCell(row, 1, u.getUsername(), dataStyle);
            createCell(row, 2, u.getRealName(), dataStyle);
            createCell(row, 3, getUserTypeText(u.getUserType()), dataStyle);
            createCell(row, 4, u.getEmail(), dataStyle);
            createCell(row, 5, u.getPhone(), dataStyle);
            createCell(row, 6, u.getCreateTime() != null ? u.getCreateTime().format(dtf) : "-", dataStyle);
            createCell(row, 7, u.getStatus(), dataStyle);
        }

        autoSizeColumns(sheet, headers.length);
    }

    private void exportToCSV(HttpServletResponse response, java.util.Set<String> selectedTypes, LocalDate startDate, LocalDate endDate) throws Exception {
        response.reset();
        response.setContentType("text/csv;charset=UTF-8");
        response.setCharacterEncoding("UTF-8");

        java.time.format.DateTimeFormatter dtf = java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd");
        String dateStr = startDate != null && endDate != null
            ? startDate.format(dtf) + "_" + endDate.format(dtf)
            : java.time.LocalDate.now().format(dtf);
        String fileName = "统计数据_" + dateStr + ".csv";
        String encodedFileName = java.net.URLEncoder.encode(fileName, "UTF-8").replaceAll("\\+", "%20");
        response.setHeader("Content-Disposition", "attachment; filename*=UTF-8''" + encodedFileName);

        // 添加BOM以解决中文乱码
        java.io.OutputStream out = response.getOutputStream();
        out.write(new byte[]{(byte) 0xEF, (byte) 0xBB, (byte) 0xBF});

        java.io.PrintWriter writer = new java.io.PrintWriter(new java.io.OutputStreamWriter(out, "UTF-8"));

        // 简化版CSV导出，只导出汇总数据
        writer.println("数据类型,数值");
        writer.println("导出时间," + java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));

        if (startDate != null && endDate != null) {
            writer.println("统计时间范围," + startDate + " 至 " + endDate);
        }

        writer.println();

        // 导出各类型数据的统计汇总
        Map<String, Object> overview = getOverviewStatistics();

        if (selectedTypes.contains("tasks")) {
            Map<String, Object> tasks = (Map<String, Object>) overview.get("tasks");
            writer.println("=== 任务数据 ===");
            writer.println("总任务数," + tasks.get("total"));
            writer.println("今日新增," + tasks.get("today"));
            writer.println("已完成," + tasks.get("completed"));
            writer.println("待执行," + tasks.get("pending"));
            writer.println("执行中," + tasks.get("executing"));
            writer.println();
        }

        if (selectedTypes.contains("aircraft")) {
            Map<String, Object> aircraft = (Map<String, Object>) overview.get("aircraft");
            writer.println("=== 飞行器数据 ===");
            writer.println("总飞行器数," + aircraft.get("total"));
            writer.println("正常," + aircraft.get("normal"));
            writer.println("故障," + aircraft.get("fault"));
            writer.println("飞行中," + aircraft.get("flying"));
            writer.println("已审批," + aircraft.get("approved"));
            writer.println();
        }

        if (selectedTypes.contains("flights")) {
            Map<String, Object> flights = (Map<String, Object>) overview.get("flights");
            writer.println("=== 飞行数据 ===");
            writer.println("总飞行时长(秒)," + flights.get("totalDuration"));
            writer.println("总飞行距离(km)," + flights.get("totalDistance"));
            writer.println("总飞行架次," + flights.get("totalCount"));
            writer.println();
        }

        if (selectedTypes.contains("violations")) {
            Map<String, Object> violations = (Map<String, Object>) overview.get("violations");
            writer.println("=== 违规记录 ===");
            writer.println("总违规数," + violations.get("total"));
            writer.println("待处理," + violations.get("pending"));
            writer.println("已处理," + violations.get("resolved"));
            writer.println("黑飞," + violations.get("blackFly"));
            writer.println();
        }

        if (selectedTypes.contains("warnings")) {
            Map<String, Object> warnings = (Map<String, Object>) overview.get("warnings");
            writer.println("=== 自动预警 ===");
            writer.println("总预警数," + warnings.get("total"));
            writer.println("活跃," + warnings.get("active"));
            writer.println("处理中," + warnings.get("handling"));
            writer.println("已解决," + warnings.get("resolved"));
            writer.println();
        }

        if (selectedTypes.contains("airspace")) {
            Map<String, Object> airspace = (Map<String, Object>) overview.get("airspace");
            writer.println("=== 空域数据 ===");
            writer.println("总空域数," + airspace.get("total"));
            writer.println();
        }

        if (selectedTypes.contains("users")) {
            Map<String, Object> users = (Map<String, Object>) overview.get("users");
            writer.println("=== 用户数据 ===");
            writer.println("总用户数," + users.get("total"));
            writer.println("个人用户," + users.get("individual"));
            writer.println("企业用户," + users.get("enterprise"));
            writer.println("管理员," + users.get("admin"));
            writer.println();
        }

        writer.flush();
        writer.close();
    }

    private void createCell(org.apache.poi.ss.usermodel.Row row, int column, Object value, org.apache.poi.ss.usermodel.CellStyle style) {
        org.apache.poi.ss.usermodel.Cell cell = row.createCell(column);
        if (value == null) {
            cell.setCellValue("-");
        } else if (value instanceof Number) {
            cell.setCellValue(((Number) value).doubleValue());
        } else {
            cell.setCellValue(value.toString());
        }
        cell.setCellStyle(style);
    }

    private void autoSizeColumns(org.apache.poi.ss.usermodel.Sheet sheet, int columnCount) {
        for (int i = 0; i < columnCount; i++) {
            sheet.autoSizeColumn(i);
            int width = sheet.getColumnWidth(i);
            sheet.setColumnWidth(i, Math.min(width + 1000, 20000));
        }
    }

    private String getStatusText(Integer status) {
        if (status == null) return "-";
        switch (status) {
            case 0: return "故障";
            case 1: return "正常";
            case 2: return "飞行中";
            case 3: return "维修中";
            default: return String.valueOf(status);
        }
    }

    private String getUserTypeText(Integer userType) {
        if (userType == null) return "-";
        switch (userType) {
            case 0: return "系统管理员";
            case 1: return "操作员";
            case 2: return "观察员";
            default: return String.valueOf(userType);
        }
    }

    @Override
    public Map<String, Object> getExportPreview(String dataTypes, String startDate, String endDate) throws Exception {
        Map<String, Object> result = new HashMap<>();

        // 解析数据类型
        java.util.Set<String> selectedTypes = new java.util.HashSet<>();
        if (dataTypes != null && !dataTypes.isEmpty()) {
            String[] types = dataTypes.split(",");
            for (String type : types) {
                selectedTypes.add(type.trim());
            }
        }

        // 解析时间范围
        LocalDate start = null;
        LocalDate end = null;
        if (startDate != null && !startDate.isEmpty()) {
            start = LocalDate.parse(startDate);
        }
        if (endDate != null && !endDate.isEmpty()) {
            end = LocalDate.parse(endDate);
        }
        final LocalDate finalStart = start;
        final LocalDate finalEnd = end;

        // 任务数据
        if (selectedTypes.contains("tasks")) {
            List<UavTask> tasks = taskMapper.selectList(new UavTask());
            if (finalStart != null || finalEnd != null) {
                tasks = tasks.stream()
                    .filter(t -> {
                        if (t.getCreateTime() == null) return false;
                        if (finalStart != null && t.getCreateTime().toLocalDate().isBefore(finalStart)) return false;
                        if (finalEnd != null && t.getCreateTime().toLocalDate().isAfter(finalEnd)) return false;
                        return true;
                    })
                    .collect(Collectors.toList());
            }
            result.put("tasks", tasks);
        }

        // 飞行器数据
        if (selectedTypes.contains("aircraft")) {
            List<UavAircraft> aircraft = aircraftMapper.selectList(new UavAircraft());
            result.put("aircraft", aircraft);
        }

        // 飞行数据
        if (selectedTypes.contains("flights")) {
            List<FlightLog> logs = flightLogMapper.selectList(new FlightLog());
            if (finalStart != null || finalEnd != null) {
                logs = logs.stream()
                    .filter(l -> {
                        if (l.getStartTime() == null) return false;
                        if (finalStart != null && l.getStartTime().toLocalDate().isBefore(finalStart)) return false;
                        if (finalEnd != null && l.getStartTime().toLocalDate().isAfter(finalEnd)) return false;
                        return true;
                    })
                    .collect(Collectors.toList());
            }
            result.put("flights", logs);
        }

        // 违规记录
        if (selectedTypes.contains("violations")) {
            List<UavViolationRecord> violations = violationMapper.selectList(new UavViolationRecord());
            if (finalStart != null || finalEnd != null) {
                violations = violations.stream()
                    .filter(v -> {
                        if (v.getViolationTime() == null) return false;
                        if (finalStart != null && v.getViolationTime().toLocalDate().isBefore(finalStart)) return false;
                        if (finalEnd != null && v.getViolationTime().toLocalDate().isAfter(finalEnd)) return false;
                        return true;
                    })
                    .collect(Collectors.toList());
            }
            result.put("violations", violations);
        }

        // 预警记录
        if (selectedTypes.contains("warnings")) {
            List<UavAutoWarning> warnings = autoWarningMapper.selectPage(0, 10000, null, null, null);
            if (finalStart != null || finalEnd != null) {
                warnings = warnings.stream()
                    .filter(w -> {
                        if (w.getCreateTime() == null) return false;
                        if (finalStart != null && w.getCreateTime().toLocalDate().isBefore(finalStart)) return false;
                        if (finalEnd != null && w.getCreateTime().toLocalDate().isAfter(finalEnd)) return false;
                        return true;
                    })
                    .collect(Collectors.toList());
            }
            result.put("warnings", warnings);
        }

        // 空域数据
        if (selectedTypes.contains("airspace")) {
            List<Airspace> airspaces = airspaceMapper.selectEnabled();
            result.put("airspace", airspaces);
        }

        // 用户数据
        if (selectedTypes.contains("users")) {
            List<SysUser> users = userMapper.selectList(new SysUser());
            if (finalStart != null || finalEnd != null) {
                users = users.stream()
                    .filter(u -> {
                        if (u.getCreateTime() == null) return false;
                        if (finalStart != null && u.getCreateTime().toLocalDate().isBefore(finalStart)) return false;
                        if (finalEnd != null && u.getCreateTime().toLocalDate().isAfter(finalEnd)) return false;
                        return true;
                    })
                    .collect(Collectors.toList());
            }
            result.put("users", users);
        }

        return result;
    }

    @Override
    public void exportSelectedStatistics(HttpServletResponse response, String format, String dataTypes, String selectedIds) throws Exception {
        // 解析数据类型
        java.util.Set<String> selectedTypes = new java.util.HashSet<>();
        if (dataTypes != null && !dataTypes.isEmpty()) {
            String[] types = dataTypes.split(",");
            for (String type : types) {
                selectedTypes.add(type.trim());
            }
        }

        // 解析选中的ID (格式: "type1:id1,id2,id3;type2:id1,id2")
        java.util.Map<String, java.util.Set<Long>> selectedDataMap = new HashMap<>();
        if (selectedIds != null && !selectedIds.isEmpty()) {
            String[] typeIds = selectedIds.split(";");
            for (String typeId : typeIds) {
                String[] parts = typeId.split(":");
                if (parts.length == 2) {
                    String type = parts[0].trim();
                    String[] idArray = parts[1].split(",");
                    java.util.Set<Long> ids = new java.util.HashSet<>();
                    for (String idStr : idArray) {
                        if (!idStr.isEmpty()) {
                            ids.add(Long.parseLong(idStr.trim()));
                        }
                    }
                    selectedDataMap.put(type, ids);
                }
            }
        }

        if (selectedTypes.isEmpty()) {
            throw new RuntimeException("请至少选择一种数据类型");
        }

        // 根据格式导出
        if ("csv".equalsIgnoreCase(format)) {
            exportSelectedToCSV(response, selectedTypes, selectedDataMap);
        } else {
            // 默认导出Excel
            exportSelectedToExcel(response, selectedTypes, selectedDataMap);
        }
    }

    private void exportSelectedToExcel(HttpServletResponse response, java.util.Set<String> selectedTypes, java.util.Map<String, java.util.Set<Long>> selectedDataMap) throws Exception {
        org.apache.poi.ss.usermodel.Workbook workbook = new org.apache.poi.xssf.usermodel.XSSFWorkbook();

        try {
            // 标题行样式
            org.apache.poi.ss.usermodel.CellStyle titleStyle = workbook.createCellStyle();
            org.apache.poi.ss.usermodel.Font titleFont = workbook.createFont();
            titleFont.setBold(true);
            titleFont.setFontHeightInPoints((short) 14);
            titleStyle.setFont(titleFont);
            titleStyle.setAlignment(org.apache.poi.ss.usermodel.HorizontalAlignment.CENTER);

            // 表头样式
            org.apache.poi.ss.usermodel.CellStyle headerStyle = workbook.createCellStyle();
            headerStyle.setFillForegroundColor(org.apache.poi.ss.usermodel.IndexedColors.LIGHT_BLUE.getIndex());
            headerStyle.setFillPattern(org.apache.poi.ss.usermodel.FillPatternType.SOLID_FOREGROUND);
            headerStyle.setBorderTop(org.apache.poi.ss.usermodel.BorderStyle.THIN);
            headerStyle.setBorderBottom(org.apache.poi.ss.usermodel.BorderStyle.THIN);
            headerStyle.setBorderLeft(org.apache.poi.ss.usermodel.BorderStyle.THIN);
            headerStyle.setBorderRight(org.apache.poi.ss.usermodel.BorderStyle.THIN);
            headerStyle.setAlignment(org.apache.poi.ss.usermodel.HorizontalAlignment.CENTER);
            headerStyle.setVerticalAlignment(org.apache.poi.ss.usermodel.VerticalAlignment.CENTER);
            org.apache.poi.ss.usermodel.Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerFont.setColor(org.apache.poi.ss.usermodel.IndexedColors.WHITE.getIndex());
            headerStyle.setFont(headerFont);

            // 数据样式
            org.apache.poi.ss.usermodel.CellStyle dataStyle = workbook.createCellStyle();
            dataStyle.setBorderTop(org.apache.poi.ss.usermodel.BorderStyle.THIN);
            dataStyle.setBorderBottom(org.apache.poi.ss.usermodel.BorderStyle.THIN);
            dataStyle.setBorderLeft(org.apache.poi.ss.usermodel.BorderStyle.THIN);
            dataStyle.setBorderRight(org.apache.poi.ss.usermodel.BorderStyle.THIN);
            dataStyle.setAlignment(org.apache.poi.ss.usermodel.HorizontalAlignment.LEFT);
            dataStyle.setVerticalAlignment(org.apache.poi.ss.usermodel.VerticalAlignment.CENTER);

            int sheetIndex = 0;

            // 1. 任务数据
            if (selectedTypes.contains("tasks")) {
                java.util.Set<Long> taskIds = selectedDataMap.get("tasks");
                createSelectedTasksSheet(workbook, sheetIndex++, titleStyle, headerStyle, dataStyle, taskIds);
            }

            // 2. 飞行器数据
            if (selectedTypes.contains("aircraft")) {
                java.util.Set<Long> aircraftIds = selectedDataMap.get("aircraft");
                createSelectedAircraftSheet(workbook, sheetIndex++, titleStyle, headerStyle, dataStyle, aircraftIds);
            }

            // 3. 飞行数据
            if (selectedTypes.contains("flights")) {
                java.util.Set<Long> flightIds = selectedDataMap.get("flights");
                createSelectedFlightsSheet(workbook, sheetIndex++, titleStyle, headerStyle, dataStyle, flightIds);
            }

            // 4. 违规记录
            if (selectedTypes.contains("violations")) {
                java.util.Set<Long> violationIds = selectedDataMap.get("violations");
                createSelectedViolationsSheet(workbook, sheetIndex++, titleStyle, headerStyle, dataStyle, violationIds);
            }

            // 5. 预警记录
            if (selectedTypes.contains("warnings")) {
                java.util.Set<Long> warningIds = selectedDataMap.get("warnings");
                createSelectedWarningsSheet(workbook, sheetIndex++, titleStyle, headerStyle, dataStyle, warningIds);
            }

            // 6. 空域数据
            if (selectedTypes.contains("airspace")) {
                java.util.Set<Long> airspaceIds = selectedDataMap.get("airspace");
                createSelectedAirspaceSheet(workbook, sheetIndex++, titleStyle, headerStyle, dataStyle, airspaceIds);
            }

            // 7. 用户数据
            if (selectedTypes.contains("users")) {
                java.util.Set<Long> userIds = selectedDataMap.get("users");
                createSelectedUsersSheet(workbook, sheetIndex++, titleStyle, headerStyle, dataStyle, userIds);
            }

            // 设置响应头
            response.reset();
            response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            response.setCharacterEncoding("UTF-8");

            java.time.format.DateTimeFormatter dtf = java.time.format.DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
            String fileName = "选中数据_" + java.time.LocalDateTime.now().format(dtf) + ".xlsx";
            String encodedFileName = java.net.URLEncoder.encode(fileName, "UTF-8").replaceAll("\\+", "%20");
            response.setHeader("Content-Disposition", "attachment; filename*=UTF-8''" + encodedFileName);

            // 写入输出流
            java.io.OutputStream out = response.getOutputStream();
            workbook.write(out);
            out.flush();
            out.close();
        } finally {
            workbook.close();
        }
    }

    private void createSelectedTasksSheet(org.apache.poi.ss.usermodel.Workbook workbook, int index,
                                          org.apache.poi.ss.usermodel.CellStyle titleStyle,
                                          org.apache.poi.ss.usermodel.CellStyle headerStyle,
                                          org.apache.poi.ss.usermodel.CellStyle dataStyle,
                                          java.util.Set<Long> selectedIds) {
        org.apache.poi.ss.usermodel.Sheet sheet = workbook.createSheet("任务数据");

        // 标题
        org.apache.poi.ss.usermodel.Row titleRow = sheet.createRow(0);
        org.apache.poi.ss.usermodel.Cell titleCell = titleRow.createCell(0);
        titleCell.setCellValue("任务统计数据（已选中）");
        titleCell.setCellStyle(titleStyle);
        sheet.addMergedRegion(new org.apache.poi.ss.util.CellRangeAddress(0, 0, 0, 9));

        // 表头
        org.apache.poi.ss.usermodel.Row headerRow = sheet.createRow(1);
        String[] headers = {"任务编号", "任务名称", "任务类型", "状态", "审批状态", "创建时间", "执行开始时间", "执行结束时间", "飞行器", "操作员"};
        for (int i = 0; i < headers.length; i++) {
            org.apache.poi.ss.usermodel.Cell cell = headerRow.createCell(i);
            cell.setCellValue(headers[i]);
            cell.setCellStyle(headerStyle);
        }

        // 数据
        List<UavTask> tasks = taskMapper.selectList(new UavTask());
        if (selectedIds != null && !selectedIds.isEmpty()) {
            tasks = tasks.stream().filter(t -> selectedIds.contains(t.getId())).collect(Collectors.toList());
        }

        java.time.format.DateTimeFormatter dtf = java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        for (int i = 0; i < tasks.size(); i++) {
            UavTask task = tasks.get(i);
            org.apache.poi.ss.usermodel.Row row = sheet.createRow(i + 2);
            createCell(row, 0, task.getTaskNo(), dataStyle);
            createCell(row, 1, task.getTaskName(), dataStyle);
            createCell(row, 2, task.getTaskType(), dataStyle);
            createCell(row, 3, task.getStatus(), dataStyle);
            createCell(row, 4, task.getApprovalStatus(), dataStyle);
            createCell(row, 5, task.getCreateTime() != null ? task.getCreateTime().format(dtf) : "-", dataStyle);
            createCell(row, 6, task.getStartTime() != null ? task.getStartTime().format(dtf) : "-", dataStyle);
            createCell(row, 7, task.getEndTime() != null ? task.getEndTime().format(dtf) : "-", dataStyle);
            createCell(row, 8, task.getAircraftId(), dataStyle);
            createCell(row, 9, task.getCreatorId(), dataStyle);
        }

        autoSizeColumns(sheet, headers.length);
    }

    private void createSelectedAircraftSheet(org.apache.poi.ss.usermodel.Workbook workbook, int index,
                                              org.apache.poi.ss.usermodel.CellStyle titleStyle,
                                              org.apache.poi.ss.usermodel.CellStyle headerStyle,
                                              org.apache.poi.ss.usermodel.CellStyle dataStyle,
                                              java.util.Set<Long> selectedIds) {
        org.apache.poi.ss.usermodel.Sheet sheet = workbook.createSheet("飞行器数据");

        org.apache.poi.ss.usermodel.Row titleRow = sheet.createRow(0);
        org.apache.poi.ss.usermodel.Cell titleCell = titleRow.createCell(0);
        titleCell.setCellValue("飞行器统计数据（已选中）");
        titleCell.setCellStyle(titleStyle);
        sheet.addMergedRegion(new org.apache.poi.ss.util.CellRangeAddress(0, 0, 0, 7));

        org.apache.poi.ss.usermodel.Row headerRow = sheet.createRow(1);
        String[] headers = {"飞行器ID", "名称", "型号", "类型", "状态", "审批状态", "注册时间", "所属企业"};
        for (int i = 0; i < headers.length; i++) {
            org.apache.poi.ss.usermodel.Cell cell = headerRow.createCell(i);
            cell.setCellValue(headers[i]);
            cell.setCellStyle(headerStyle);
        }

        List<UavAircraft> aircraft = aircraftMapper.selectList(new UavAircraft());
        if (selectedIds != null && !selectedIds.isEmpty()) {
            aircraft = aircraft.stream().filter(a -> selectedIds.contains(a.getId())).collect(Collectors.toList());
        }

        java.time.format.DateTimeFormatter dtf = java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        for (int i = 0; i < aircraft.size(); i++) {
            UavAircraft a = aircraft.get(i);
            org.apache.poi.ss.usermodel.Row row = sheet.createRow(i + 2);
            createCell(row, 0, a.getId(), dataStyle);
            createCell(row, 1, a.getAircraftName(), dataStyle);
            createCell(row, 2, a.getAircraftNo(), dataStyle);
            createCell(row, 3, a.getAircraftType(), dataStyle);
            createCell(row, 4, getStatusText(a.getStatus()), dataStyle);
            createCell(row, 5, a.getApprovalStatus(), dataStyle);
            createCell(row, 6, a.getCreateTime() != null ? a.getCreateTime().format(dtf) : "-", dataStyle);
            createCell(row, 7, a.getOwnerId(), dataStyle);
        }

        autoSizeColumns(sheet, headers.length);
    }

    private void createSelectedFlightsSheet(org.apache.poi.ss.usermodel.Workbook workbook, int index,
                                            org.apache.poi.ss.usermodel.CellStyle titleStyle,
                                            org.apache.poi.ss.usermodel.CellStyle headerStyle,
                                            org.apache.poi.ss.usermodel.CellStyle dataStyle,
                                            java.util.Set<Long> selectedIds) {
        org.apache.poi.ss.usermodel.Sheet sheet = workbook.createSheet("飞行数据");

        org.apache.poi.ss.usermodel.Row titleRow = sheet.createRow(0);
        org.apache.poi.ss.usermodel.Cell titleCell = titleRow.createCell(0);
        titleCell.setCellValue("飞行日志统计数据（已选中）");
        titleCell.setCellStyle(titleStyle);
        sheet.addMergedRegion(new org.apache.poi.ss.util.CellRangeAddress(0, 0, 0, 10));

        org.apache.poi.ss.usermodel.Row headerRow = sheet.createRow(1);
        String[] headers = {"飞行ID", "任务ID", "起飞时间", "降落时间", "飞行时长(秒)", "飞行距离(km)", "最大高度(m)", "平均速度(km/h)", "电池使用率(%)", "状态", "备注"};
        for (int i = 0; i < headers.length; i++) {
            org.apache.poi.ss.usermodel.Cell cell = headerRow.createCell(i);
            cell.setCellValue(headers[i]);
            cell.setCellStyle(headerStyle);
        }

        List<FlightLog> logs = flightLogMapper.selectList(new FlightLog());
        if (selectedIds != null && !selectedIds.isEmpty()) {
            logs = logs.stream().filter(l -> selectedIds.contains(l.getId())).collect(Collectors.toList());
        }

        java.time.format.DateTimeFormatter dtf = java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        for (int i = 0; i < logs.size(); i++) {
            FlightLog log = logs.get(i);
            org.apache.poi.ss.usermodel.Row row = sheet.createRow(i + 2);
            createCell(row, 0, log.getId(), dataStyle);
            createCell(row, 1, log.getTaskId(), dataStyle);
            createCell(row, 2, log.getStartTime() != null ? log.getStartTime().format(dtf) : "-", dataStyle);
            createCell(row, 3, log.getEndTime() != null ? log.getEndTime().format(dtf) : "-", dataStyle);
            createCell(row, 4, log.getFlightDuration(), dataStyle);
            createCell(row, 5, log.getFlightDistance(), dataStyle);
            createCell(row, 6, log.getMaxAltitude(), dataStyle);
            createCell(row, 7, log.getAvgSpeed(), dataStyle);
            createCell(row, 8, log.getBatteryUsage(), dataStyle);
            createCell(row, 9, log.getStatus(), dataStyle);
            createCell(row, 10, log.getRemarks(), dataStyle);
        }

        autoSizeColumns(sheet, headers.length);
    }

    private void createSelectedViolationsSheet(org.apache.poi.ss.usermodel.Workbook workbook, int index,
                                              org.apache.poi.ss.usermodel.CellStyle titleStyle,
                                              org.apache.poi.ss.usermodel.CellStyle headerStyle,
                                              org.apache.poi.ss.usermodel.CellStyle dataStyle,
                                              java.util.Set<Long> selectedIds) {
        org.apache.poi.ss.usermodel.Sheet sheet = workbook.createSheet("违规记录");

        org.apache.poi.ss.usermodel.Row titleRow = sheet.createRow(0);
        org.apache.poi.ss.usermodel.Cell titleCell = titleRow.createCell(0);
        titleCell.setCellValue("违规记录统计数据（已选中）");
        titleCell.setCellStyle(titleStyle);
        sheet.addMergedRegion(new org.apache.poi.ss.util.CellRangeAddress(0, 0, 0, 9));

        org.apache.poi.ss.usermodel.Row headerRow = sheet.createRow(1);
        String[] headers = {"违规ID", "违规类型", "严重程度", "违规时间", "飞行器ID", "任务ID", "是否黑飞", "状态", "处理备注"};
        for (int i = 0; i < headers.length; i++) {
            org.apache.poi.ss.usermodel.Cell cell = headerRow.createCell(i);
            cell.setCellValue(headers[i]);
            cell.setCellStyle(headerStyle);
        }

        List<UavViolationRecord> violations = violationMapper.selectList(new UavViolationRecord());
        if (selectedIds != null && !selectedIds.isEmpty()) {
            violations = violations.stream().filter(v -> selectedIds.contains(v.getId())).collect(Collectors.toList());
        }

        java.time.format.DateTimeFormatter dtf = java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        for (int i = 0; i < violations.size(); i++) {
            UavViolationRecord v = violations.get(i);
            org.apache.poi.ss.usermodel.Row row = sheet.createRow(i + 2);
            createCell(row, 0, v.getId(), dataStyle);
            createCell(row, 1, v.getViolationType(), dataStyle);
            createCell(row, 2, v.getSeverity(), dataStyle);
            createCell(row, 3, v.getViolationTime() != null ? v.getViolationTime().format(dtf) : "-", dataStyle);
            createCell(row, 4, v.getAircraftId(), dataStyle);
            createCell(row, 5, v.getTaskId(), dataStyle);
            createCell(row, 6, v.getIsBlackFly() != null && v.getIsBlackFly() == 1 ? "是" : "否", dataStyle);
            createCell(row, 7, v.getStatus(), dataStyle);
            createCell(row, 8, v.getHandleRemark(), dataStyle);
        }

        autoSizeColumns(sheet, headers.length);
    }

    private void createSelectedWarningsSheet(org.apache.poi.ss.usermodel.Workbook workbook, int index,
                                              org.apache.poi.ss.usermodel.CellStyle titleStyle,
                                              org.apache.poi.ss.usermodel.CellStyle headerStyle,
                                              org.apache.poi.ss.usermodel.CellStyle dataStyle,
                                              java.util.Set<Long> selectedIds) {
        org.apache.poi.ss.usermodel.Sheet sheet = workbook.createSheet("预警记录");

        org.apache.poi.ss.usermodel.Row titleRow = sheet.createRow(0);
        org.apache.poi.ss.usermodel.Cell titleCell = titleRow.createCell(0);
        titleCell.setCellValue("自动预警统计数据（已选中）");
        titleCell.setCellStyle(titleStyle);
        sheet.addMergedRegion(new org.apache.poi.ss.util.CellRangeAddress(0, 0, 0, 8));

        org.apache.poi.ss.usermodel.Row headerRow = sheet.createRow(1);
        String[] headers = {"预警ID", "预警类型", "预警级别", "预警时间", "飞行器ID", "位置", "状态", "处理时间", "处理结果"};
        for (int i = 0; i < headers.length; i++) {
            org.apache.poi.ss.usermodel.Cell cell = headerRow.createCell(i);
            cell.setCellValue(headers[i]);
            cell.setCellStyle(headerStyle);
        }

        List<UavAutoWarning> warnings = autoWarningMapper.selectPage(0, 10000, null, null, null);
        if (selectedIds != null && !selectedIds.isEmpty()) {
            warnings = warnings.stream().filter(w -> selectedIds.contains(w.getId())).collect(Collectors.toList());
        }

        java.time.format.DateTimeFormatter dtf = java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        for (int i = 0; i < warnings.size(); i++) {
            UavAutoWarning w = warnings.get(i);
            org.apache.poi.ss.usermodel.Row row = sheet.createRow(i + 2);
            createCell(row, 0, w.getId(), dataStyle);
            createCell(row, 1, w.getWarningType(), dataStyle);
            createCell(row, 2, w.getWarningLevel(), dataStyle);
            createCell(row, 3, w.getCreateTime() != null ? w.getCreateTime().format(dtf) : "-", dataStyle);
            createCell(row, 4, w.getAircraftId(), dataStyle);
            createCell(row, 5, String.format("%.6f, %.6f", w.getLocationLng(), w.getLocationLat()), dataStyle);
            createCell(row, 6, w.getStatus(), dataStyle);
            createCell(row, 7, w.getHandleTime() != null ? w.getHandleTime().format(dtf) : "-", dataStyle);
            createCell(row, 8, w.getHandleRemark(), dataStyle);
        }

        autoSizeColumns(sheet, headers.length);
    }

    private void createSelectedAirspaceSheet(org.apache.poi.ss.usermodel.Workbook workbook, int index,
                                             org.apache.poi.ss.usermodel.CellStyle titleStyle,
                                             org.apache.poi.ss.usermodel.CellStyle headerStyle,
                                             org.apache.poi.ss.usermodel.CellStyle dataStyle,
                                             java.util.Set<Long> selectedIds) {
        org.apache.poi.ss.usermodel.Sheet sheet = workbook.createSheet("空域数据");

        org.apache.poi.ss.usermodel.Row titleRow = sheet.createRow(0);
        org.apache.poi.ss.usermodel.Cell titleCell = titleRow.createCell(0);
        titleCell.setCellValue("空域统计数据（已选中）");
        titleCell.setCellStyle(titleStyle);
        sheet.addMergedRegion(new org.apache.poi.ss.util.CellRangeAddress(0, 0, 0, 7));

        org.apache.poi.ss.usermodel.Row headerRow = sheet.createRow(1);
        String[] headers = {"空域ID", "空域名称", "空域类型", "形状类型", "最小高度(m)", "最大高度(m)", "状态", "描述"};
        for (int i = 0; i < headers.length; i++) {
            org.apache.poi.ss.usermodel.Cell cell = headerRow.createCell(i);
            cell.setCellValue(headers[i]);
            cell.setCellStyle(headerStyle);
        }

        List<Airspace> airspaces = airspaceMapper.selectEnabled();
        if (selectedIds != null && !selectedIds.isEmpty()) {
            airspaces = airspaces.stream().filter(a -> selectedIds.contains(a.getId())).collect(Collectors.toList());
        }

        java.time.format.DateTimeFormatter dtf = java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        for (int i = 0; i < airspaces.size(); i++) {
            Airspace a = airspaces.get(i);
            org.apache.poi.ss.usermodel.Row row = sheet.createRow(i + 2);
            createCell(row, 0, a.getId(), dataStyle);
            createCell(row, 1, a.getAirspaceName(), dataStyle);
            createCell(row, 2, a.getAirspaceType(), dataStyle);
            createCell(row, 3, a.getShapeType(), dataStyle);
            createCell(row, 4, a.getMinAltitude(), dataStyle);
            createCell(row, 5, a.getMaxAltitude(), dataStyle);
            createCell(row, 6, a.getStatus(), dataStyle);
            createCell(row, 7, a.getDescription(), dataStyle);
        }

        autoSizeColumns(sheet, headers.length);
    }

    private void createSelectedUsersSheet(org.apache.poi.ss.usermodel.Workbook workbook, int index,
                                         org.apache.poi.ss.usermodel.CellStyle titleStyle,
                                         org.apache.poi.ss.usermodel.CellStyle headerStyle,
                                         org.apache.poi.ss.usermodel.CellStyle dataStyle,
                                         java.util.Set<Long> selectedIds) {
        org.apache.poi.ss.usermodel.Sheet sheet = workbook.createSheet("用户数据");

        org.apache.poi.ss.usermodel.Row titleRow = sheet.createRow(0);
        org.apache.poi.ss.usermodel.Cell titleCell = titleRow.createCell(0);
        titleCell.setCellValue("用户统计数据（已选中）");
        titleCell.setCellStyle(titleStyle);
        sheet.addMergedRegion(new org.apache.poi.ss.util.CellRangeAddress(0, 0, 0, 7));

        org.apache.poi.ss.usermodel.Row headerRow = sheet.createRow(1);
        String[] headers = {"用户ID", "用户名", "真实姓名", "用户类型", "邮箱", "电话", "创建时间", "状态"};
        for (int i = 0; i < headers.length; i++) {
            org.apache.poi.ss.usermodel.Cell cell = headerRow.createCell(i);
            cell.setCellValue(headers[i]);
            cell.setCellStyle(headerStyle);
        }

        List<SysUser> users = userMapper.selectList(new SysUser());
        if (selectedIds != null && !selectedIds.isEmpty()) {
            users = users.stream().filter(u -> selectedIds.contains(u.getId())).collect(Collectors.toList());
        }

        java.time.format.DateTimeFormatter dtf = java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        for (int i = 0; i < users.size(); i++) {
            SysUser u = users.get(i);
            org.apache.poi.ss.usermodel.Row row = sheet.createRow(i + 2);
            createCell(row, 0, u.getId(), dataStyle);
            createCell(row, 1, u.getUsername(), dataStyle);
            createCell(row, 2, u.getRealName(), dataStyle);
            createCell(row, 3, getUserTypeText(u.getUserType()), dataStyle);
            createCell(row, 4, u.getEmail(), dataStyle);
            createCell(row, 5, u.getPhone(), dataStyle);
            createCell(row, 6, u.getCreateTime() != null ? u.getCreateTime().format(dtf) : "-", dataStyle);
            createCell(row, 7, u.getStatus(), dataStyle);
        }

        autoSizeColumns(sheet, headers.length);
    }

    private void exportSelectedToCSV(HttpServletResponse response, java.util.Set<String> selectedTypes, java.util.Map<String, java.util.Set<Long>> selectedDataMap) throws Exception {
        response.reset();
        response.setContentType("text/csv;charset=UTF-8");
        response.setCharacterEncoding("UTF-8");

        java.time.format.DateTimeFormatter dtf = java.time.format.DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
        String fileName = "选中数据_" + java.time.LocalDateTime.now().format(dtf) + ".csv";
        String encodedFileName = java.net.URLEncoder.encode(fileName, "UTF-8").replaceAll("\\+", "%20");
        response.setHeader("Content-Disposition", "attachment; filename*=UTF-8''" + encodedFileName);

        // 添加BOM以解决中文乱码
        java.io.OutputStream out = response.getOutputStream();
        out.write(new byte[]{(byte) 0xEF, (byte) 0xBB, (byte) 0xBF});

        java.io.PrintWriter writer = new java.io.PrintWriter(new java.io.OutputStreamWriter(out, "UTF-8"));

        writer.println("数据类型,选中数量");
        writer.println("导出时间," + java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));

        writer.println();

        if (selectedTypes.contains("tasks")) {
            List<UavTask> tasks = taskMapper.selectList(new UavTask());
            java.util.Set<Long> taskIds = selectedDataMap.get("tasks");
            if (taskIds != null && !taskIds.isEmpty()) {
                tasks = tasks.stream().filter(t -> taskIds.contains(t.getId())).collect(Collectors.toList());
            }
            writer.println("=== 任务数据 ===");
            writer.println("选中数量," + tasks.size());
            writer.println();
        }

        if (selectedTypes.contains("aircraft")) {
            List<UavAircraft> aircraft = aircraftMapper.selectList(new UavAircraft());
            java.util.Set<Long> aircraftIds = selectedDataMap.get("aircraft");
            if (aircraftIds != null && !aircraftIds.isEmpty()) {
                aircraft = aircraft.stream().filter(a -> aircraftIds.contains(a.getId())).collect(Collectors.toList());
            }
            writer.println("=== 飞行器数据 ===");
            writer.println("选中数量," + aircraft.size());
            writer.println();
        }

        if (selectedTypes.contains("flights")) {
            List<FlightLog> logs = flightLogMapper.selectList(new FlightLog());
            java.util.Set<Long> flightIds = selectedDataMap.get("flights");
            if (flightIds != null && !flightIds.isEmpty()) {
                logs = logs.stream().filter(l -> flightIds.contains(l.getId())).collect(Collectors.toList());
            }
            writer.println("=== 飞行数据 ===");
            writer.println("选中数量," + logs.size());
            writer.println();
        }

        if (selectedTypes.contains("violations")) {
            List<UavViolationRecord> violations = violationMapper.selectList(new UavViolationRecord());
            java.util.Set<Long> violationIds = selectedDataMap.get("violations");
            if (violationIds != null && !violationIds.isEmpty()) {
                violations = violations.stream().filter(v -> violationIds.contains(v.getId())).collect(Collectors.toList());
            }
            writer.println("=== 违规记录 ===");
            writer.println("选中数量," + violations.size());
            writer.println();
        }

        if (selectedTypes.contains("warnings")) {
            List<UavAutoWarning> warnings = autoWarningMapper.selectPage(0, 10000, null, null, null);
            java.util.Set<Long> warningIds = selectedDataMap.get("warnings");
            if (warningIds != null && !warningIds.isEmpty()) {
                warnings = warnings.stream().filter(w -> warningIds.contains(w.getId())).collect(Collectors.toList());
            }
            writer.println("=== 自动预警 ===");
            writer.println("选中数量," + warnings.size());
            writer.println();
        }

        if (selectedTypes.contains("airspace")) {
            List<Airspace> airspaces = airspaceMapper.selectEnabled();
            java.util.Set<Long> airspaceIds = selectedDataMap.get("airspace");
            if (airspaceIds != null && !airspaceIds.isEmpty()) {
                airspaces = airspaces.stream().filter(a -> airspaceIds.contains(a.getId())).collect(Collectors.toList());
            }
            writer.println("=== 空域数据 ===");
            writer.println("选中数量," + airspaces.size());
            writer.println();
        }

        if (selectedTypes.contains("users")) {
            List<SysUser> users = userMapper.selectList(new SysUser());
            java.util.Set<Long> userIds = selectedDataMap.get("users");
            if (userIds != null && !userIds.isEmpty()) {
                users = users.stream().filter(u -> userIds.contains(u.getId())).collect(Collectors.toList());
            }
            writer.println("=== 用户数据 ===");
            writer.println("选中数量," + users.size());
            writer.println();
        }

        writer.flush();
        writer.close();
    }
}
