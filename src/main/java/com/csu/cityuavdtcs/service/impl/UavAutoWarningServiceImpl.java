package com.csu.cityuavdtcs.service.impl;

import com.csu.cityuavdtcs.entity.Airspace;
import com.csu.cityuavdtcs.entity.UavAutoWarning;
import com.csu.cityuavdtcs.entity.UavViolationRecord;
import com.csu.cityuavdtcs.entity.AircraftRealtimePosition;
import com.csu.cityuavdtcs.mapper.AirspaceMapper;
import com.csu.cityuavdtcs.mapper.UavAutoWarningMapper;
import com.csu.cityuavdtcs.mapper.UavTaskMapper;
import com.csu.cityuavdtcs.mapper.UavViolationRecordMapper;
import com.csu.cityuavdtcs.mapper.AircraftRealtimePositionMapper;
import com.csu.cityuavdtcs.mapper.UavAircraftMapper;
import com.csu.cityuavdtcs.service.AdminAutoJudgeConfigService;
import com.csu.cityuavdtcs.service.UavAutoWarningService;
import com.csu.cityuavdtcs.dto.WarningStrategyConfig;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class UavAutoWarningServiceImpl implements UavAutoWarningService {

    private static final Logger log = LoggerFactory.getLogger(UavAutoWarningServiceImpl.class);

    private final UavAutoWarningMapper warningMapper;
    private final AirspaceMapper airspaceMapper;
    private final UavTaskMapper taskMapper;
    private final UavViolationRecordMapper violationRecordMapper;
    private final AircraftRealtimePositionMapper positionMapper;
    private final UavAircraftMapper aircraftMapper;
    private final ObjectMapper objectMapper;
    private final AdminAutoJudgeConfigService configService;

    // 默认预警配置（如果数据库配置不可用时的后备值）
    private static final double DEFAULT_PROXIMITY_THRESHOLD = 100.0;  // 飞行器距离过近阈值（米）
    private static final double DEFAULT_NO_FLY_ZONE_MARGIN = 50.0;    // 禁飞区预警边界距离（米）
    private static final int DEFAULT_TRAFFIC_DENSITY_THRESHOLD = 10;  // 单个区域飞行器数量阈值
    private static final double DEFAULT_TRAFFIC_AREA_RADIUS = 500.0;  // 拥堵检测区域半径（米）
    private static final long DEFAULT_WARNING_INTERVAL_MINUTES = 5;   // 同一预警间隔时间（分钟）

    // 需要同时记录为违规的预警类型
    private static final Set<String> VIOLATION_WARNING_TYPES = new HashSet<>(Arrays.asList(
        UavAutoWarning.TYPE_NO_FLY_ZONE,
        UavAutoWarning.TYPE_HIGH_SPEED,
        UavAutoWarning.TYPE_GEOFENCE_BREACH,
        "ALTITUDE_VIOLATION"  // 限制区高度违规
    ));

    public UavAutoWarningServiceImpl(UavAutoWarningMapper warningMapper,
                                     AirspaceMapper airspaceMapper,
                                     UavTaskMapper taskMapper,
                                     UavViolationRecordMapper violationRecordMapper,
                                     AircraftRealtimePositionMapper positionMapper,
                                     UavAircraftMapper aircraftMapper,
                                     ObjectMapper objectMapper,
                                     AdminAutoJudgeConfigService configService) {
        this.warningMapper = warningMapper;
        this.airspaceMapper = airspaceMapper;
        this.taskMapper = taskMapper;
        this.violationRecordMapper = violationRecordMapper;
        this.positionMapper = positionMapper;
        this.aircraftMapper = aircraftMapper;
        this.objectMapper = objectMapper;
        this.configService = configService;
    }

    @Override
    public UavAutoWarning create(UavAutoWarning warning) {
        warning.setStatus(UavAutoWarning.STATUS_ACTIVE);
        warning.setCreateTime(LocalDateTime.now());
        warningMapper.insert(warning);
        return warning;
    }

    @Override
    public UavAutoWarning update(UavAutoWarning warning) {
        warningMapper.updateById(warning);
        return warningMapper.selectById(warning.getId());
    }

    @Override
    public void delete(Long id) {
        warningMapper.deleteById(id);
    }

    @Override
    public UavAutoWarning getById(Long id) {
        return warningMapper.selectById(id);
    }

    @Override
    public List<UavAutoWarning> getActiveList() {
        return warningMapper.selectActiveList();
    }

    @Override
    public List<UavAutoWarning> getByStatus(String status) {
        return warningMapper.selectByStatus(status);
    }

    @Override
    public List<UavAutoWarning> getByWarningType(String warningType) {
        return warningMapper.selectByWarningType(warningType);
    }

    @Override
    public void handle(Long id, Long handlerId, String status, String remark) {
        warningMapper.updateStatus(id, status, handlerId, remark);
    }

    @Override
    public Map<String, Object> getStatistics() {
        Map<String, Object> stats = new HashMap<>();
        stats.put("totalActive", warningMapper.countActive());
        stats.put("noFlyZoneCount", warningMapper.countByType(UavAutoWarning.TYPE_NO_FLY_ZONE));
        stats.put("unregisteredCount", warningMapper.countByType(UavAutoWarning.TYPE_UNREGISTERED));
        stats.put("unauthorizedCount", warningMapper.countByType(UavAutoWarning.TYPE_UNAUTHORIZED));
        stats.put("proximityCount", warningMapper.countByType(UavAutoWarning.TYPE_PROXIMITY));
        stats.put("trafficDensityCount", warningMapper.countByType(UavAutoWarning.TYPE_TRAFFIC_DENSITY));
        stats.put("highSpeedCount", warningMapper.countByType(UavAutoWarning.TYPE_HIGH_SPEED));
        stats.put("geofenceBreachCount", warningMapper.countByType(UavAutoWarning.TYPE_GEOFENCE_BREACH));
        stats.put("criticalCount", warningMapper.countActiveByLevel(UavAutoWarning.LEVEL_CRITICAL));
        stats.put("highCount", warningMapper.countActiveByLevel(UavAutoWarning.LEVEL_HIGH));
        // 添加按状态统计的字段
        stats.put("active", warningMapper.countByStatus(UavAutoWarning.STATUS_ACTIVE));
        stats.put("handling", warningMapper.countByStatus(UavAutoWarning.STATUS_HANDLING));
        stats.put("total", warningMapper.countByCondition(null, null, null));
        return stats;
    }

    @Override
    public Map<String, Object> listPage(Integer page, Integer size, String warningType, String warningLevel, String status) {
        Map<String, Object> result = new HashMap<>();
        int offset = (page - 1) * size;
        List<UavAutoWarning> list = warningMapper.selectPage(offset, size, warningType, warningLevel, status);
        long total = warningMapper.countByCondition(warningType, warningLevel, status);
        result.put("list", list);
        result.put("total", total);
        return result;
    }

    /**
     * 获取当前预警配置
     */
    private WarningStrategyConfig getCurrentWarningConfig() {
        try {
            return configService.getWarningConfig();
        } catch (Exception e) {
            log.warn("获取预警配置失败，使用默认配置", e);
            WarningStrategyConfig defaultConfig = new WarningStrategyConfig();
            defaultConfig.setProximityThreshold(DEFAULT_PROXIMITY_THRESHOLD);
            defaultConfig.setNoFlyZoneMargin(DEFAULT_NO_FLY_ZONE_MARGIN);
            defaultConfig.setTrafficDensityThreshold(DEFAULT_TRAFFIC_DENSITY_THRESHOLD);
            defaultConfig.setCriticalProximityThreshold(30.0);
            defaultConfig.setProximityAltitudeDiff(50.0);
            defaultConfig.setTrafficGridSize(0.001);
            defaultConfig.setWarningIntervalMinutes((int) DEFAULT_WARNING_INTERVAL_MINUTES);
            defaultConfig.setEnableNoFlyZoneWarning(true);
            defaultConfig.setEnableProximityWarning(true);
            defaultConfig.setEnableTrafficDensityWarning(true);
            return defaultConfig;
        }
    }

    @Override
    @Transactional
    public void autoDetectWarnings(List<Map<String, Object>> aircraftList) {
        if (aircraftList == null || aircraftList.isEmpty()) {
            return;
        }

        WarningStrategyConfig config = getCurrentWarningConfig();
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime sinceTime = now.minusMinutes(config.getWarningIntervalMinutes());

        log.debug("开始自动预警检测，共{}架飞行器", aircraftList.size());

        // 1. 获取所有禁飞区
        List<Airspace> noFlyZones = airspaceMapper.selectListByType("PROHIBITED");
        List<Airspace> restrictedZones = airspaceMapper.selectListByType("RESTRICTED");

        // 2. 检测每架飞行器
        for (Map<String, Object> aircraft : aircraftList) {
            Long aircraftId = aircraft.get("id") != null ? Long.valueOf(aircraft.get("id").toString()) : null;
            String aircraftNo = (String) aircraft.get("aircraftNo");
            String aircraftName = (String) aircraft.get("aircraftName");
            BigDecimal lat = getBigDecimal(aircraft.get("locationLat"));
            BigDecimal lng = getBigDecimal(aircraft.get("locationLng"));
            Integer altitude = getInteger(aircraft.get("locationAltitude"));

            if (lat == null || lng == null) {
                continue;
            }

            // 2.1 检测禁飞区入侵
            checkNoFlyZone(aircraftId, aircraftNo, aircraftName, lat, lng, altitude,
                          noFlyZones, restrictedZones, sinceTime, config);

            // 2.2 异常飞行器检测（已在违规记录中处理）
            // 这里可以补充额外的异常检测逻辑
            
            // 2.3 检测高速
            checkHighSpeed(aircraftId, aircraftNo, aircraftName, lat, lng, altitude,
                          getBigDecimal(aircraft.get("currentSpeed")), sinceTime, config);
            
            // 2.4 检测地理围栏偏航
            if (aircraftId != null) {
                checkGeofenceBreach(aircraftId, aircraftNo, aircraftName, lat, lng, altitude,
                                   sinceTime, config);
            }
        }

        // 3. 检测飞行器间距离过近
        checkProximity(aircraftList, sinceTime, config);

        // 4. 检测区域拥堵
        checkTrafficDensity(aircraftList, sinceTime, config);
    }

    /**
     * 检测禁飞区入侵
     */
    private void checkNoFlyZone(Long aircraftId, String aircraftNo, String aircraftName,
                                 BigDecimal lat, BigDecimal lng, Integer altitude,
                                 List<Airspace> noFlyZones, List<Airspace> restrictedZones,
                                 LocalDateTime sinceTime, WarningStrategyConfig config) {
        // 如果未启用禁飞区预警，则跳过检查
        if (!config.isEnableNoFlyZoneWarning()) {
            return;
        }

        // 检查禁飞区
        for (Airspace zone : noFlyZones) {
            if (!isZoneActive(zone)) {
                continue;
            }

            double distance = calculateDistanceToZone(lat, lng, zone);

            if (distance <= 0) {
                // 已在禁飞区内
                createWarningIfNotExists(aircraftId, aircraftNo, aircraftName,
                    UavAutoWarning.TYPE_NO_FLY_ZONE,
                    UavAutoWarning.LEVEL_CRITICAL,
                    "飞行器进入禁飞区",
                    String.format("飞行器已进入禁飞区【%s】，请立即撤离！", zone.getAirspaceName()),
                    lat, lng, altitude, zone.getId(), zone.getAirspaceName(), sinceTime);
            } else if (distance <= config.getNoFlyZoneMargin()) {
                // 接近禁飞区边界
                createWarningIfNotExists(aircraftId, aircraftNo, aircraftName,
                    UavAutoWarning.TYPE_NO_FLY_ZONE,
                    UavAutoWarning.LEVEL_HIGH,
                    "飞行器接近禁飞区",
                    String.format("飞行器距离禁飞区【%s】边界仅%.0f米，请注意！",
                        zone.getAirspaceName(), distance),
                    lat, lng, altitude, zone.getId(), zone.getAirspaceName(), sinceTime);
            }
        }

        // 检查限制区
        for (Airspace zone : restrictedZones) {
            if (!isZoneActive(zone)) {
                continue;
            }

            double distance = calculateDistanceToZone(lat, lng, zone);

            if (distance <= 0) {
                // 已在限制区内，检查高度
                if (zone.getMinAltitude() != null && zone.getMaxAltitude() != null
                    && altitude != null) {
                    if (altitude < zone.getMinAltitude() || altitude > zone.getMaxAltitude()) {
                        createWarningIfNotExists(aircraftId, aircraftNo, aircraftName,
                            "ALTITUDE_VIOLATION",
                            UavAutoWarning.LEVEL_MEDIUM,
                            "飞行器高度违规",
                            String.format("飞行器在限制区【%s】内高度%d米，超出规定范围(%d-%d米)",
                                zone.getAirspaceName(), altitude,
                                zone.getMinAltitude(), zone.getMaxAltitude()),
                            lat, lng, altitude, zone.getId(), zone.getAirspaceName(), sinceTime);
                    }
                }
            }
        }
    }

    /**
     * 检测飞行器间距离过近
     */
    private void checkProximity(List<Map<String, Object>> aircraftList, LocalDateTime sinceTime, WarningStrategyConfig config) {
        // 如果未启用飞行器间距预警，则跳过检查
        if (!config.isEnableProximityWarning()) {
            return;
        }
        
        for (int i = 0; i < aircraftList.size(); i++) {
            Map<String, Object> a1 = aircraftList.get(i);
            BigDecimal lat1 = getBigDecimal(a1.get("locationLat"));
            BigDecimal lng1 = getBigDecimal(a1.get("locationLng"));
            Integer alt1 = getInteger(a1.get("locationAltitude"));

            if (lat1 == null || lng1 == null) continue;

            for (int j = i + 1; j < aircraftList.size(); j++) {
                Map<String, Object> a2 = aircraftList.get(j);
                BigDecimal lat2 = getBigDecimal(a2.get("locationLat"));
                BigDecimal lng2 = getBigDecimal(a2.get("locationLng"));
                Integer alt2 = getInteger(a2.get("locationAltitude"));

                if (lat2 == null || lng2 == null) continue;

                double distance = calculateDistance(lat1, lng1, lat2, lng2);
                
                // 考虑高度差
                double altDiff = 0;
                if (alt1 != null && alt2 != null) {
                    altDiff = Math.abs(alt1 - alt2);
                }

                // 如果水平距离小于阈值且高度差小于配置值，则预警
                if (distance < config.getProximityThreshold() && altDiff < config.getProximityAltitudeDiff()) {
                    Long id1 = a1.get("id") != null ? Long.valueOf(a1.get("id").toString()) : null;
                    Long id2 = a2.get("id") != null ? Long.valueOf(a2.get("id").toString()) : null;
                    String no1 = (String) a1.get("aircraftNo");
                    String no2 = (String) a2.get("aircraftNo");
                    String name1 = (String) a1.get("aircraftName");
                    String name2 = (String) a2.get("aircraftName");

                    // 根据距离判断预警级别
                    String warningLevel = distance < config.getCriticalProximityThreshold() ? 
                        UavAutoWarning.LEVEL_CRITICAL : UavAutoWarning.LEVEL_HIGH;

                    // 为两架飞行器都创建预警
                    createWarningIfNotExists(id1, no1, name1,
                        UavAutoWarning.TYPE_PROXIMITY,
                        warningLevel,
                        "飞行器距离过近",
                        String.format("与飞行器【%s】距离仅%.0f米，存在碰撞风险！", 
                            name2 != null ? name2 : no2, distance),
                        lat1, lng1, alt1, id2, no2, sinceTime);

                    createWarningIfNotExists(id2, no2, name2,
                        UavAutoWarning.TYPE_PROXIMITY,
                        warningLevel,
                        "飞行器距离过近",
                        String.format("与飞行器【%s】距离仅%.0f米，存在碰撞风险！", 
                            name1 != null ? name1 : no1, distance),
                        lat2, lng2, alt2, id1, no1, sinceTime);
                }
            }
        }
    }

    /**
     * 检测区域拥堵
     */
    private void checkTrafficDensity(List<Map<String, Object>> aircraftList, LocalDateTime sinceTime, WarningStrategyConfig config) {
        // 如果未启用区域拥堵预警，则跳过检查
        if (!config.isEnableTrafficDensityWarning()) {
            return;
        }
        
        if (aircraftList.size() < config.getTrafficDensityThreshold()) {
            return;
        }

        // 按区域聚类飞行器
        Map<String, List<Map<String, Object>>> clusters = new HashMap<>();
        double gridSize = config.getTrafficGridSize();
        
        for (Map<String, Object> aircraft : aircraftList) {
            BigDecimal lat = getBigDecimal(aircraft.get("locationLat"));
            BigDecimal lng = getBigDecimal(aircraft.get("locationLng"));
            
            if (lat == null || lng == null) continue;

            // 使用配置的网格大小进行聚类
            String gridKey = String.format("%.6f,%.6f", 
                Math.floor(lng.doubleValue() / gridSize) * gridSize,
                Math.floor(lat.doubleValue() / gridSize) * gridSize);
            
            clusters.computeIfAbsent(gridKey, k -> new ArrayList<>()).add(aircraft);
        }

        // 检查每个聚类
        for (Map.Entry<String, List<Map<String, Object>>> entry : clusters.entrySet()) {
            List<Map<String, Object>> cluster = entry.getValue();
            
            if (cluster.size() >= config.getTrafficDensityThreshold()) {
                // 该区域飞行器过多
                String[] coords = entry.getKey().split(",");
                BigDecimal centerLng = new BigDecimal(coords[0]);
                BigDecimal centerLat = new BigDecimal(coords[1]);

                // 为该区域的每架飞行器创建预警（简化：只创建一个区域预警）
                Map<String, Object> firstAircraft = cluster.get(0);
                Long aircraftId = firstAircraft.get("id") != null ? 
                    Long.valueOf(firstAircraft.get("id").toString()) : null;

                createWarningIfNotExists(null, null, null,
                    UavAutoWarning.TYPE_TRAFFIC_DENSITY,
                    UavAutoWarning.LEVEL_MEDIUM,
                    "区域飞行器拥堵",
                    String.format("当前区域（%.3f,%.3f）内有%d架飞行器，请注意避让！", 
                        centerLng, centerLat, cluster.size()),
                    centerLat, centerLng, null, null, 
                    String.valueOf(cluster.size()), sinceTime);
            }
        }
    }

    /**
     * 创建预警（如果不存在相同的活跃预警）
     * 如果是需要记录为违规的预警类型，同时创建违规记录并记录轨迹
     */
    private void createWarningIfNotExists(Long aircraftId, String aircraftNo, String aircraftName,
                                          String warningType, String warningLevel,
                                          String warningTitle, String warningContent,
                                          BigDecimal lat, BigDecimal lng, Integer altitude,
                                          Long relatedId, String relatedInfo,
                                          LocalDateTime sinceTime) {
        // 检查是否已存在相同预警
        UavAutoWarning existing = warningMapper.selectLatestActiveByAircraftAndType(
            aircraftId, aircraftNo, warningType, sinceTime);

        if (existing != null) {
            log.debug("预警已存在，跳过: {} - {}", aircraftNo, warningType);
            return;
        }

        UavAutoWarning warning = new UavAutoWarning();
        warning.setAircraftId(aircraftId);
        warning.setAircraftNo(aircraftNo);
        warning.setAircraftName(aircraftName);
        warning.setWarningType(warningType);
        warning.setWarningLevel(warningLevel);
        warning.setWarningTitle(warningTitle);
        warning.setWarningContent(warningContent);
        warning.setLocationLat(lat);
        warning.setLocationLng(lng);
        warning.setAltitude(altitude);
        warning.setRelatedId(relatedId);
        warning.setRelatedInfo(relatedInfo);
        warning.setStatus(UavAutoWarning.STATUS_ACTIVE);
        warning.setCreateTime(LocalDateTime.now());

        warningMapper.insert(warning);
        log.info("创建自动预警: {} - {} - {}", aircraftNo, warningType, warningTitle);

        // 如果是需要记录为违规的预警类型，同时创建违规记录并记录轨迹
        if (VIOLATION_WARNING_TYPES.contains(warningType) && aircraftId != null) {
            createViolationRecordForWarning(aircraftId, aircraftNo, aircraftName,
                warningType, warningContent, lat, lng, altitude, sinceTime, warningTitle);
        }
    }

    /**
     * 为预警创建对应的违规记录，并记录轨迹点（前5个点）
     */
    private void createViolationRecordForWarning(Long aircraftId, String aircraftNo, String aircraftName,
                                                  String warningType, String warningContent,
                                                  BigDecimal lat, BigDecimal lng, Integer altitude,
                                                  LocalDateTime sinceTime, String violationTitle) {
        try {
            // 检查飞行器是否为未注册
            boolean isUnregistered = checkIsUnregistered(aircraftId, aircraftNo);

            // 将预警类型映射到违规类型
            String violationType = mapWarningTypeToViolationType(warningType);

            // 如果是未注册飞行器，同时创建两条违规记录：一条UNREGISTERED，一条实际的违规类型
            if (isUnregistered && aircraftId != null) {
                // 1. 创建"未注册飞行器"违规记录
                createUnregisteredViolationIfNotExists(aircraftId, aircraftNo, aircraftName, lat, lng, altitude, sinceTime);

                // 2. 为"闯入禁飞区"等违规创建描述更明确的记录
                createSpecificViolationRecord(aircraftId, aircraftNo, aircraftName, violationType,
                    warningContent + "（未注册飞行器）", lat, lng, altitude, sinceTime, violationTitle);
            } else {
                // 注册飞行器，直接创建常规违规记录
                createSpecificViolationRecord(aircraftId, aircraftNo, aircraftName, violationType,
                    warningContent, lat, lng, altitude, sinceTime, violationTitle);
            }
        } catch (Exception e) {
            log.error("创建违规记录失败: aircraftNo={}, type={}, error={}", aircraftNo, warningType, e.getMessage());
        }
    }

    /**
     * 检查飞行器是否为未注册
     */
    private boolean checkIsUnregistered(Long aircraftId, String aircraftNo) {
        if (aircraftId == null) {
            return true; // aircraftId为null，视为未注册
        }
        var aircraft = aircraftMapper.selectById(aircraftId);
        return aircraft == null || !"APPROVED".equalsIgnoreCase(aircraft.getApprovalStatus());
    }

    /**
     * 创建"未注册飞行器"违规记录（如果不存在）
     */
    private void createUnregisteredViolationIfNotExists(Long aircraftId, String aircraftNo, String aircraftName,
                                                        BigDecimal lat, BigDecimal lng, Integer altitude,
                                                        LocalDateTime sinceTime) {
        try {
            // 查询最近的违规记录（不带时间限制）
            List<UavViolationRecord> existingList = violationRecordMapper.selectList(
                new UavViolationRecord() {{
                    setAircraftNo(aircraftNo);
                    setViolationType("UNREGISTERED");
                    setStatus("PENDING");
                }}
            );

            // 如果存在未处理的违规记录，追加轨迹点
            if (existingList != null && !existingList.isEmpty()) {
                UavViolationRecord existing = existingList.get(0); // 取最新的一条
                String routePoint = String.format("[%s,%s,%d]", lng, lat, altitude != null ? altitude : 100);
                if (!isRoutePointExists(existing.getRealRoutePoints(), routePoint)) {
                    violationRecordMapper.appendRoutePoint(existing.getId(), routePoint);
                    log.debug("追加未注册飞行器轨迹点: aircraftNo={}", aircraftNo);
                }
                return;
            }

            // 获取历史轨迹点（未知飞行器查询更长的时间范围以获取所有轨迹）
            String historicalRoutePoints = getAllRoutePointsForUnregistered(aircraftId);

            // 创建新的违规记录
            UavViolationRecord record = new UavViolationRecord();
            record.setAircraftId(aircraftId);
            record.setAircraftNo(aircraftNo);
            record.setAircraftName(aircraftName);
            record.setTaskId(null);
            record.setViolationType("UNREGISTERED");
            record.setSeverity("MODERATE");
            record.setDescription("未注册飞行器");
            record.setLocationLat(lat);
            record.setLocationLng(lng);
            record.setAltitude(altitude);
            record.setRealRoutePoints(historicalRoutePoints);
            record.setViolationTime(LocalDateTime.now());
            record.setStatus("PENDING");
            record.setCreateTime(LocalDateTime.now());
            record.setIsBlackFly(0);

            violationRecordMapper.insert(record);
            log.info("创建未注册飞行器违规记录: aircraftNo={}", aircraftNo);
        } catch (Exception e) {
            log.error("创建未注册违规记录失败: aircraftNo={}, error={}", aircraftNo, e.getMessage());
        }
    }

    /**
     * 创建特定类型的违规记录
     */
    private void createSpecificViolationRecord(Long aircraftId, String aircraftNo, String aircraftName,
                                               String violationType, String description,
                                               BigDecimal lat, BigDecimal lng, Integer altitude,
                                               LocalDateTime sinceTime, String violationTitle) {
        try {
            UavViolationRecord existing = violationRecordMapper.selectLatestByAircraftNoAndType(
                aircraftNo, violationType, sinceTime);

            if (existing != null) {
                LocalDateTime lastTime = existing.getUpdateTime() != null ? existing.getUpdateTime() : existing.getViolationTime();
                if (lastTime != null && lastTime.isAfter(sinceTime)) {
                    // 追加当前轨迹点
                    String routePoint = String.format("[%s,%s,%d]", lng, lat, altitude != null ? altitude : 100);
                    if (!isRoutePointExists(existing.getRealRoutePoints(), routePoint)) {
                        violationRecordMapper.appendRoutePoint(existing.getId(), routePoint);
                        log.debug("追加违规轨迹点: aircraftNo={}, type={}", aircraftNo, violationType);
                    }
                    return;
                }
            }

            // 获取前5个历史轨迹点
            String historicalRoutePoints = getRecentRoutePoints(aircraftId, 5);

            // 创建新的违规记录
            UavViolationRecord record = new UavViolationRecord();
            record.setAircraftId(aircraftId);
            record.setAircraftNo(aircraftNo);
            record.setAircraftName(aircraftName);
            record.setTaskId(null);
            record.setViolationType(violationType);
            record.setSeverity(resolveSeverity(violationType, null));
            record.setDescription(description);
            record.setLocationLat(lat);
            record.setLocationLng(lng);
            record.setAltitude(altitude);
            record.setRealRoutePoints(historicalRoutePoints);
            record.setViolationTime(LocalDateTime.now());
            record.setStatus("PENDING");
            record.setCreateTime(LocalDateTime.now());
            record.setIsBlackFly(0);

            violationRecordMapper.insert(record);
            log.info("为预警创建违规记录: aircraftNo={}, type={}, title={}", aircraftNo, violationType, violationTitle);
        } catch (Exception e) {
            log.error("创建违规记录失败: aircraftNo={}, type={}, error={}", aircraftNo, violationType, e.getMessage());
        }
    }

    /**
     * 将预警类型映射到违规类型
     */
    private String mapWarningTypeToViolationType(String warningType) {
        switch (warningType) {
            case UavAutoWarning.TYPE_NO_FLY_ZONE:
                return "NO_FLY_ZONE_VIOLATION";
            case UavAutoWarning.TYPE_HIGH_SPEED:
                return "HIGH_SPEED_VIOLATION";
            case UavAutoWarning.TYPE_GEOFENCE_BREACH:
                return "GEOFENCE_BREACH";
            case "ALTITUDE_VIOLATION":
                return "ALTITUDE_VIOLATION";
            default:
                return warningType;
        }
    }

    /**
     * 获取飞行器最近的轨迹点（前N个点）
     */
    private String getRecentRoutePoints(Long aircraftId, int count) {
        try {
            LocalDateTime endTime = LocalDateTime.now();
            LocalDateTime startTime = endTime.minusMinutes(5); // 查询最近5分钟的数据

            List<AircraftRealtimePosition> positions = positionMapper.selectTrajectoryByAircraftId(aircraftId, startTime, endTime);

            if (positions == null || positions.isEmpty()) {
                return null;
            }

            // 最多取前count个点（按时间顺序，最早的在前）
            int actualCount = Math.min(count, positions.size());
            StringBuilder routePoints = new StringBuilder();

            for (int i = 0; i < actualCount; i++) {
                AircraftRealtimePosition pos = positions.get(i);
                Integer alt = pos.getLocationAltitude() != null ? pos.getLocationAltitude() : 100;
                String point = String.format("[%s,%s,%d]", pos.getLocationLng(), pos.getLocationLat(), alt);
                if (i > 0) {
                    routePoints.append(",");
                }
                routePoints.append(point);
            }

            return routePoints.toString();
        } catch (Exception e) {
            log.error("获取最近轨迹点失败: aircraftId={}, error={}", aircraftId, e.getMessage());
            return null;
        }
    }

    /**
     * 获取未知飞行器的所有轨迹点（查询最近1小时的所有点）
     */
    private String getAllRoutePointsForUnregistered(Long aircraftId) {
        try {
            LocalDateTime endTime = LocalDateTime.now();
            LocalDateTime startTime = endTime.minusHours(1); // 查询最近1小时的数据

            List<AircraftRealtimePosition> positions = positionMapper.selectTrajectoryByAircraftId(aircraftId, startTime, endTime);

            if (positions == null || positions.isEmpty()) {
                return null;
            }

            // 取所有点（按时间顺序，最早的在前）
            StringBuilder routePoints = new StringBuilder();

            for (int i = 0; i < positions.size(); i++) {
                AircraftRealtimePosition pos = positions.get(i);
                Integer alt = pos.getLocationAltitude() != null ? pos.getLocationAltitude() : 100;
                String point = String.format("[%s,%s,%d]", pos.getLocationLng(), pos.getLocationLat(), alt);
                if (i > 0) {
                    routePoints.append(",");
                }
                routePoints.append(point);
            }

            return routePoints.toString();
        } catch (Exception e) {
            log.error("获取未知飞行器所有轨迹点失败: aircraftId={}, error={}", aircraftId, e.getMessage());
            return null;
        }
    }

    /**
     * 检查轨迹点是否已存在于轨迹中
     */
    private boolean isRoutePointExists(String realRoutePoints, String routePoint) {
        if (realRoutePoints == null || realRoutePoints.isEmpty()) {
            return false;
        }
        return realRoutePoints.contains(routePoint);
    }

    /**
     * 解析违规严重程度
     */
    private String resolveSeverity(String violationType, BigDecimal deviationValue) {
        if ("NO_FLY_ZONE_VIOLATION".equals(violationType)) {
            return "MAJOR";
        }
        if ("HIGH_SPEED_VIOLATION".equals(violationType)) {
            return "MODERATE";
        }
        if ("ALTITUDE_VIOLATION".equals(violationType)) {
            return "MODERATE";
        }
        if ("GEOFENCE_BREACH".equals(violationType)) {
            return "MODERATE";
        }
        return "MODERATE";
    }

    /**
     * 检查空域是否处于活动状态
     */
    private boolean isZoneActive(Airspace zone) {
        if (zone.getStatus() == null || zone.getStatus() != 1) {
            return false;
        }
        
        // 检查临时禁飞时间
        if (zone.getNoFlyStartTime() != null && zone.getNoFlyEndTime() != null) {
            LocalDateTime now = LocalDateTime.now();
            return now.isAfter(zone.getNoFlyStartTime()) && now.isBefore(zone.getNoFlyEndTime());
        }
        
        return true;
    }

    /**
     * 计算点到空域的距离（负数表示在区域内）
     */
    private double calculateDistanceToZone(BigDecimal lat, BigDecimal lng, Airspace zone) {
        if ("CIRCLE".equals(zone.getShapeType()) && zone.getCircleCenter() != null) {
            // 圆形区域
            String[] center = zone.getCircleCenter().split(",");
            double centerLng = Double.parseDouble(center[0].trim());
            double centerLat = Double.parseDouble(center[1].trim());
            double radius = zone.getCircleRadius() != null ? zone.getCircleRadius() : 500;

            double distance = calculateDistance(lat, lng, 
                new BigDecimal(centerLat), new BigDecimal(centerLng));
            
            return distance - radius;
        }
        
        if ("POLYGON".equals(zone.getShapeType()) && zone.getBoundaryPolygon() != null) {
            try {
                java.util.List<Map<String, Object>> points = objectMapper.readValue(zone.getBoundaryPolygon(), java.util.List.class);
                if (points != null && points.size() >= 3) {
                    boolean isInside = false;
                    double px = lng.doubleValue();
                    double py = lat.doubleValue();
                    for (int i = 0, j = points.size() - 1; i < points.size(); j = i++) {
                        Map<String, Object> pi = points.get(i);
                        Map<String, Object> pj = points.get(j);
                        double ix = Double.parseDouble(pi.get("lng").toString());
                        double iy = Double.parseDouble(pi.get("lat").toString());
                        double jx = Double.parseDouble(pj.get("lng").toString());
                        double jy = Double.parseDouble(pj.get("lat").toString());
                        
                        if (((iy > py) != (jy > py)) &&
                            (px < (jx - ix) * (py - iy) / (jy - iy) + ix)) {
                            isInside = !isInside;
                        }
                    }
                    if (isInside) {
                        return -1; // 内部，返回负数表示入侵
                    }
                }
            } catch (Exception e) {
                log.error("解析多边形点位失败: {}", e.getMessage());
            }
        }
        
        // 多边形区域：简化处理，返回边界框距离
        return 1000; // 默认返回较远距离
    }

    /**
     * 计算两点之间的距离（米）
     */
    private double calculateDistance(BigDecimal lat1, BigDecimal lng1, BigDecimal lat2, BigDecimal lng2) {
        double earthRadius = 6371000; // 地球半径（米）
        
        double lat1Rad = Math.toRadians(lat1.doubleValue());
        double lat2Rad = Math.toRadians(lat2.doubleValue());
        double deltaLat = Math.toRadians(lat2.doubleValue() - lat1.doubleValue());
        double deltaLng = Math.toRadians(lng2.doubleValue() - lng1.doubleValue());

        double a = Math.sin(deltaLat / 2) * Math.sin(deltaLat / 2) +
                   Math.cos(lat1Rad) * Math.cos(lat2Rad) *
                   Math.sin(deltaLng / 2) * Math.sin(deltaLng / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));

        return earthRadius * c;
    }

    /**
     * 检测高速飞行
     */
    private void checkHighSpeed(Long aircraftId, String aircraftNo, String aircraftName,
                                BigDecimal lat, BigDecimal lng, Integer altitude,
                                BigDecimal currentSpeed, LocalDateTime sinceTime, WarningStrategyConfig config) {
        if (!config.isEnableHighSpeedWarning()) {
            return;
        }
        
        if (currentSpeed == null) return;
        
        if (currentSpeed.doubleValue() > config.getHighSpeedThreshold()) {
            createWarningIfNotExists(aircraftId, aircraftNo, aircraftName,
                UavAutoWarning.TYPE_HIGH_SPEED,
                UavAutoWarning.LEVEL_HIGH,
                "飞行器速度过快",
                String.format("飞行器当前速度%.1f m/s，超过安全阈值%.1f m/s", 
                    currentSpeed.doubleValue(), config.getHighSpeedThreshold()),
                lat, lng, altitude, null, null, sinceTime);
        }
    }

    /**
     * 检测地理围栏偏航
     */
    private void checkGeofenceBreach(Long aircraftId, String aircraftNo, String aircraftName,
                                      BigDecimal lat, BigDecimal lng, Integer altitude,
                                      LocalDateTime sinceTime, WarningStrategyConfig config) {
        if (!config.isEnableGeofenceBreachWarning()) {
            return;
        }
        
        // 获取飞行器的当前任务
        LocalDateTime now = LocalDateTime.now();
        List<Map<String, Object>> activeTasks = taskMapper.selectActiveTasksByAircraftId(aircraftId, now);
        if (activeTasks.isEmpty()) {
            return;
        }
        
        // 取第一个正在执行的任务
        Map<String, Object> task = activeTasks.get(0);
        String routeInfo = (String) task.get("routeInfo");
        if (routeInfo == null || routeInfo.isEmpty()) {
            return;
        }
        
        // 计算当前位置到计划航线的偏航距离
        BigDecimal deviation = calculateRouteDeviationMeters(lat, lng, routeInfo);
        if (deviation != null && deviation.compareTo(BigDecimal.valueOf(config.getGeofenceBreachThreshold())) > 0) {
            String warningLevel = determineGeofenceBreachLevel(deviation.doubleValue(), config.getGeofenceBreachThreshold());
            createWarningIfNotExists(aircraftId, aircraftNo, aircraftName,
                UavAutoWarning.TYPE_GEOFENCE_BREACH,
                warningLevel,
                "地理围栏偏航",
                String.format("飞行器偏航%.0f米，超过安全阈值%.0f米", 
                    deviation.doubleValue(), config.getGeofenceBreachThreshold()),
                lat, lng, altitude, Long.valueOf(task.get("id").toString()), "任务航线", sinceTime);
        }
    }
    
    /**
     * 计算点到航线的偏航距离（米）
     */
    private BigDecimal calculateRouteDeviationMeters(BigDecimal lat, BigDecimal lng, String routeInfo) {
        try {
            List<double[]> planPoints = parseRouteLngLat(routeInfo);
            if (planPoints.size() < 2) {
                return null;
            }
            
            double pointLat = lat.doubleValue();
            double pointLng = lng.doubleValue();
            
            double minDistance = Double.MAX_VALUE;
            
            // 计算点到航线所有线段的垂直距离，取最小值
            for (int i = 0; i < planPoints.size() - 1; i++) {
                double[] start = planPoints.get(i);
                double[] end = planPoints.get(i + 1);
                
                double distance = pointToLineSegmentDistance(
                    pointLat, pointLng, 
                    start[1], start[0],  // lat, lng
                    end[1], end[0]       // lat, lng
                );
                
                if (distance < minDistance) {
                    minDistance = distance;
                }
            }
            
            return BigDecimal.valueOf(minDistance);
        } catch (Exception e) {
            log.error("计算航线偏航距离失败", e);
            return null;
        }
    }
    
    /**
     * 点到线段的垂直距离计算（米）
     */
    private double pointToLineSegmentDistance(double pointLat, double pointLng,
                                               double lineStartLat, double lineStartLng,
                                               double lineEndLat, double lineEndLng) {
        // 使用Haversine公式计算距离
        final int R = 6371000; // 地球半径（米）
        
        // 将经纬度转换为弧度
        double lat1 = Math.toRadians(pointLat);
        double lng1 = Math.toRadians(pointLng);
        double lat2 = Math.toRadians(lineStartLat);
        double lng2 = Math.toRadians(lineStartLng);
        double lat3 = Math.toRadians(lineEndLat);
        double lng3 = Math.toRadians(lineEndLng);
        
        // 计算线段向量
        double dLat12 = lat2 - lat1;
        double dLng12 = lng2 - lng1;
        double dLat13 = lat3 - lat1;
        double dLng13 = lng3 - lng1;
        
        // 计算投影比例 t
        double dot = dLat13 * dLat12 + dLng13 * dLng12;
        double lenSq = dLat12 * dLat12 + dLng12 * dLng12;
        double t = Math.max(0, Math.min(1, dot / lenSq));
        
        // 计算投影点
        double projLat = lat1 + t * dLat12;
        double projLng = lng1 + t * dLng12;
        
        // 计算点到投影点的距离
        double dLatProj = projLat - lat1;
        double dLngProj = projLng - lng1;
        double distance = R * Math.sqrt(dLatProj * dLatProj + dLngProj * dLngProj);
        
        return distance;
    }
    
    /**
     * 解析航线字符串为经纬度点列表
     */
    private List<double[]> parseRouteLngLat(String routeInfo) {
        List<double[]> points = new ArrayList<>();
        try {
            // 格式: [[lng1,lat1,alt1],[lng2,lat2,alt2],...] 或 [[[lng1,lat1],[lng2,lat2],...]]
            String clean = routeInfo.replaceAll("\\s+", "");
            if (clean.startsWith("[[[")) {
                // 格式: [[[lng1,lat1],[lng2,lat2],...]]
                clean = clean.substring(2, clean.length() - 2);
                String[] pointStrs = clean.split("\\],\\[");
                for (String pt : pointStrs) {
                    String[] coords = pt.split(",");
                    if (coords.length >= 2) {
                        double lng = Double.parseDouble(coords[0]);
                        double lat = Double.parseDouble(coords[1]);
                        points.add(new double[]{lng, lat});
                    }
                }
            } else {
                // 格式: [[lng1,lat1,alt1],[lng2,lat2,alt2],...]
                clean = clean.substring(1, clean.length() - 1);
                String[] pointStrs = clean.split("\\],\\[");
                for (String pt : pointStrs) {
                    pt = pt.replace("[", "").replace("]", "");
                    String[] coords = pt.split(",");
                    if (coords.length >= 2) {
                        double lng = Double.parseDouble(coords[0]);
                        double lat = Double.parseDouble(coords[1]);
                        points.add(new double[]{lng, lat});
                    }
                }
            }
        } catch (Exception e) {
            log.error("解析航线信息失败: {}", routeInfo, e);
        }
        return points;
    }
    
    /**
     * 根据偏航距离确定地理围栏偏航等级
     */
    private String determineGeofenceBreachLevel(double deviation, double threshold) {
        if (deviation > threshold * 3) {
            return UavAutoWarning.LEVEL_CRITICAL;
        } else if (deviation > threshold * 2) {
            return UavAutoWarning.LEVEL_HIGH;
        } else {
            return UavAutoWarning.LEVEL_MEDIUM;
        }
    }

    private BigDecimal getBigDecimal(Object value) {
        if (value == null) return null;
        if (value instanceof BigDecimal) return (BigDecimal) value;
        try {
            return new BigDecimal(value.toString());
        } catch (Exception e) {
            return null;
        }
    }

    private Integer getInteger(Object value) {
        if (value == null) return null;
        if (value instanceof Integer) return (Integer) value;
        try {
            return Integer.valueOf(value.toString());
        } catch (Exception e) {
            return null;
        }
    }
}
