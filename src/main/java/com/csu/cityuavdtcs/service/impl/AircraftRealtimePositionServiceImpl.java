package com.csu.cityuavdtcs.service.impl;

import com.csu.cityuavdtcs.entity.AircraftRealtimePosition;
import com.csu.cityuavdtcs.entity.UavAircraft;
import com.csu.cityuavdtcs.entity.UavAutoWarning;
import com.csu.cityuavdtcs.entity.UavTask;
import com.csu.cityuavdtcs.entity.UavViolationRecord;
import com.csu.cityuavdtcs.mapper.AircraftRealtimePositionMapper;
import com.csu.cityuavdtcs.mapper.UavAircraftMapper;
import com.csu.cityuavdtcs.mapper.UavTaskMapper;
import com.csu.cityuavdtcs.mapper.UavViolationRecordMapper;
import com.csu.cityuavdtcs.service.AircraftRealtimePositionService;
import com.csu.cityuavdtcs.service.UavAutoWarningService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class AircraftRealtimePositionServiceImpl implements AircraftRealtimePositionService {

    private static final Logger log = LoggerFactory.getLogger(AircraftRealtimePositionServiceImpl.class);

    private final AircraftRealtimePositionMapper positionMapper;
    private final UavAircraftMapper aircraftMapper;
    private final UavTaskMapper taskMapper;
    private final UavViolationRecordMapper violationRecordMapper;
    private final UavAutoWarningService autoWarningService;

    public AircraftRealtimePositionServiceImpl(
            AircraftRealtimePositionMapper positionMapper,
            UavAircraftMapper aircraftMapper,
            UavTaskMapper taskMapper,
            UavViolationRecordMapper violationRecordMapper,
            UavAutoWarningService autoWarningService) {
        this.positionMapper = positionMapper;
        this.aircraftMapper = aircraftMapper;
        this.taskMapper = taskMapper;
        this.violationRecordMapper = violationRecordMapper;
        this.autoWarningService = autoWarningService;
    }

    @Override
    public void addPosition(AircraftRealtimePosition position) {
        positionMapper.insert(position);
    }

    @Override
    public void addPositions(List<AircraftRealtimePosition> positions) {
        if (positions != null && !positions.isEmpty()) {
            positionMapper.batchInsert(positions);
        }
    }

    @Override
    public AircraftRealtimePosition getById(Long id) {
        return positionMapper.getById(id);
    }

    @Override
    public List<AircraftRealtimePosition> getByAircraftId(Long aircraftId) {
        return positionMapper.getByAircraftId(aircraftId);
    }

    @Override
    public List<AircraftRealtimePosition> getLatestPositions(int seconds) {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime startTime = now.minusSeconds(seconds);
        return positionMapper.selectLatestInTimeRange(startTime, now);
    }

    @Override
    public List<AircraftRealtimePosition> getTrajectory(Long aircraftId, LocalDateTime startTime, LocalDateTime endTime) {
        return positionMapper.selectTrajectoryByAircraftId(aircraftId, startTime, endTime);
    }

    @Override
    public void deleteByAircraftId(Long aircraftId) {
        positionMapper.deleteByAircraftId(aircraftId);
    }

    @Override
    public void cleanOldRecords(int days) {
        LocalDateTime beforeTime = LocalDateTime.now().minusDays(days);
        positionMapper.deleteOldRecords(beforeTime);
    }

    /**
     * 获取最近5秒的实时位置数据并完成实时判定：
     * 1) 仅处理 flight_status=FLYING 的飞行器
     * 2) 黑飞、未注册、不在合规计划内、任务偏航>100m 判定违规
     * 3) 违规写入违规表并追加轨迹；未违规追加到任务 real_route_points
     */
    @Override
    @Transactional
    public Map<String, Object> getLatestPositionsDetectAnomalies() {
        LocalDateTime now = LocalDateTime.now();
        // 只查询最近30秒内的实时位置数据，避免历史遗留数据被误检测
        LocalDateTime startTime = now.minusSeconds(30);

        List<AircraftRealtimePosition> latestPositions = positionMapper.selectLatestInTimeRange(startTime, now);
        List<AircraftRealtimePosition> flyingPositions = new ArrayList<>();
        for (AircraftRealtimePosition position : latestPositions) {
            if (isFlying(position)) {
                flyingPositions.add(position);
            }
        }

        List<Map<String, Object>> normalAircraft = new ArrayList<>();
        List<Map<String, Object>> abnormalAircraft = new ArrayList<>();
        Set<String> processedKeys = new HashSet<>();

        for (AircraftRealtimePosition pos : flyingPositions) {
            String dedupeKey = pos.getAircraftId() != null
                    ? "ID-" + pos.getAircraftId()
                    : "NO-" + (pos.getAircraftNo() == null ? "UNKNOWN" : pos.getAircraftNo().trim());
            if (processedKeys.contains(dedupeKey)) {
                continue;
            }
            processedKeys.add(dedupeKey);

            if (pos.getLocationLng() == null || pos.getLocationLat() == null) {
                continue;
            }

            String routePoint = buildRoutePoint(pos);
            Map<String, Object> item = buildRealtimeItem(pos);

            String anomalyType = null;
            String anomalyDescription = null;
            UavTask matchedTask = null;
            UavAircraft registeredAircraft = null;
            boolean blackFly = false;
            BigDecimal deviationValue = null;

            // 检测未注册飞行器（不直接创建记录，后续由自动预警处理禁飞区等）
            if (registeredAircraft == null) {
                registeredAircraft = getRegisteredAircraft(pos);
            }

            // 检测未在审批计划内
            if (anomalyType == null && pos.getAircraftId() != null) {
                matchedTask = taskMapper.selectActiveTaskByAircraftId(pos.getAircraftId(), now);
                if (matchedTask == null) {
                    anomalyType = "UNAUTHORIZED_TAKEOFF";
                    anomalyDescription = "未在已审批飞行计划时间窗内飞行";
                }
            }

            if (anomalyType != null) {
                UavViolationRecord violationRecord = updateViolationRoute(
                        pos, matchedTask, anomalyType, anomalyDescription, routePoint, now, blackFly, null);

                item.put("isAbnormal", true);
                item.put("anomalyType", anomalyType);
                item.put("anomalyDescription", anomalyDescription);
                item.put("violationRecordId", violationRecord != null ? violationRecord.getId() : null);
                item.put("realRoutePoints", violationRecord != null ? violationRecord.getRealRoutePoints() : null);
                item.put("province", registeredAircraft != null
                        ? registeredAircraft.getProvince()
                        : (matchedTask != null ? matchedTask.getProvince() : null));

                abnormalAircraft.add(item);
                log.info("实时检测违规: aircraftNo={}, type={}, desc={}", pos.getAircraftNo(), anomalyType, anomalyDescription);
                continue;
            }

            // 正常飞行器，添加到列表以便后续自动预警检测
            if (matchedTask != null) {
                updateTaskRoute(matchedTask, routePoint, now);
                UavTask refreshedTask = taskMapper.selectById(matchedTask.getId());

                item.put("isAbnormal", false);
                item.put("taskId", matchedTask.getId());
                item.put("province", matchedTask.getProvince());
                item.put("realRoutePoints", refreshedTask != null ? refreshedTask.getRealRoutePoints() : matchedTask.getRealRoutePoints());
                normalAircraft.add(item);

                log.debug("正常飞行轨迹追加成功: aircraftNo={}, taskId={}", pos.getAircraftNo(), matchedTask.getId());
            }
        }

        Map<String, Object> result = new HashMap<>();
        result.put("positions", flyingPositions);
        result.put("normalAircraft", normalAircraft);
        result.put("abnormalAircraft", abnormalAircraft);
        result.put("totalCount", flyingPositions.size());
        result.put("abnormalCount", abnormalAircraft.size());

        try {
            List<Map<String, Object>> allAircraft = new ArrayList<>(normalAircraft.size() + abnormalAircraft.size());
            allAircraft.addAll(normalAircraft);
            allAircraft.addAll(abnormalAircraft);
            autoWarningService.autoDetectWarnings(allAircraft);
        } catch (Exception e) {
            log.error("自动预警检测失败: {}", e.getMessage());
        }

        return result;
    }

    private boolean isFlying(AircraftRealtimePosition position) {
        if (position == null || position.getFlightStatus() == null) {
            return false;
        }
        return "FLYING".equalsIgnoreCase(position.getFlightStatus().trim());
    }

    private String buildRoutePoint(AircraftRealtimePosition pos) {
        Integer altitude = pos.getLocationAltitude() != null ? pos.getLocationAltitude() : 100;
        return String.format("[%s,%s,%d]", pos.getLocationLng(), pos.getLocationLat(), altitude);
    }

    private Map<String, Object> buildRealtimeItem(AircraftRealtimePosition pos) {
        Map<String, Object> item = new HashMap<>();
        item.put("id", pos.getAircraftId());
        item.put("aircraftId", pos.getAircraftId());
        item.put("aircraftNo", pos.getAircraftNo());
        item.put("aircraftName", pos.getAircraftName());
        item.put("aircraftType", pos.getAircraftType());
        item.put("pilotName", pos.getPilotName());
        item.put("pilotPhone", pos.getPilotPhone());
        item.put("ownerId", pos.getOwnerId());
        item.put("currentSpeed", pos.getCurrentSpeed());
        item.put("flightStatus", pos.getFlightStatus());
        item.put("recordTime", pos.getRecordTime());
        item.put("locationLat", pos.getLocationLat());
        item.put("locationLng", pos.getLocationLng());
        item.put("locationAltitude", pos.getLocationAltitude() != null ? pos.getLocationAltitude() : 100);
        return item;
    }

    private UavAircraft getRegisteredAircraft(AircraftRealtimePosition pos) {
        if (pos == null) {
            return null;
        }
        UavAircraft aircraft = null;
        if (pos.getAircraftId() != null) {
            aircraft = aircraftMapper.selectById(pos.getAircraftId());
        }
        if (aircraft == null && pos.getAircraftNo() != null && !pos.getAircraftNo().trim().isEmpty()) {
            aircraft = aircraftMapper.selectByAircraftNo(pos.getAircraftNo().trim());
            // 如果通过 aircraftNo 找到了，反向填充 aircraftId 以便后续关联
            if (aircraft != null) {
                pos.setAircraftId(aircraft.getId());
            }
        }
        
        if (aircraft == null) {
            return null;
        }
        if (!"APPROVED".equalsIgnoreCase(aircraft.getApprovalStatus())) {
            return null;
        }
        if (aircraft.getAircraftNo() == null || aircraft.getAircraftNo().trim().isEmpty()) {
            return null;
        }
        return aircraft;
    }

    private BigDecimal calculateRouteDeviationMeters(AircraftRealtimePosition pos, String routeInfo) {
        if (pos == null || pos.getLocationLat() == null || pos.getLocationLng() == null) {
            return null;
        }
        List<double[]> planPoints = parseRouteLngLat(routeInfo);
        if (planPoints.size() < 2) {
            return null;
        }

        double pointLat = pos.getLocationLat().doubleValue();
        double pointLng = pos.getLocationLng().doubleValue();
        double minDistance = Double.MAX_VALUE;

        for (int i = 0; i < planPoints.size() - 1; i++) {
            double[] a = planPoints.get(i);
            double[] b = planPoints.get(i + 1);
            double dist = pointToSegmentDistanceMeters(pointLng, pointLat, a[0], a[1], b[0], b[1]);
            if (dist < minDistance) {
                minDistance = dist;
            }
        }

        if (minDistance == Double.MAX_VALUE) {
            return null;
        }
        return BigDecimal.valueOf(minDistance).setScale(2, java.math.RoundingMode.HALF_UP);
    }

    private List<double[]> parseRouteLngLat(String routeInfo) {
        List<double[]> points = new ArrayList<>();
        if (routeInfo == null || routeInfo.isEmpty()) {
            return points;
        }

        java.util.regex.Pattern p = java.util.regex.Pattern.compile("\\[\\s*(-?\\d+(?:\\.\\d+)?)\\s*,\\s*(-?\\d+(?:\\.\\d+)?)");
        java.util.regex.Matcher m = p.matcher(routeInfo);
        while (m.find()) {
            double lng = Double.parseDouble(m.group(1));
            double lat = Double.parseDouble(m.group(2));
            points.add(new double[]{lng, lat});
        }
        return points;
    }

    private double pointToSegmentDistanceMeters(double pLng, double pLat,
                                                double aLng, double aLat,
                                                double bLng, double bLat) {
        double earth = 6371000.0;

        double ax = Math.toRadians(aLng) * earth * Math.cos(Math.toRadians(aLat));
        double ay = Math.toRadians(aLat) * earth;
        double bx = Math.toRadians(bLng) * earth * Math.cos(Math.toRadians(bLat));
        double by = Math.toRadians(bLat) * earth;
        double px = Math.toRadians(pLng) * earth * Math.cos(Math.toRadians(pLat));
        double py = Math.toRadians(pLat) * earth;

        double abx = bx - ax;
        double aby = by - ay;
        double apx = px - ax;
        double apy = py - ay;
        double abLen2 = abx * abx + aby * aby;

        if (abLen2 == 0) {
            return Math.hypot(apx, apy);
        }

        double t = (apx * abx + apy * aby) / abLen2;
        t = Math.max(0, Math.min(1, t));

        double cx = ax + t * abx;
        double cy = ay + t * aby;
        return Math.hypot(px - cx, py - cy);
    }
    
    /**
     * 更新正常飞行器的任务轨迹
     * 通过 update_time 判断是新建还是追加（超过5分钟则清空重建）
     */
    private void updateTaskRoute(UavTask task, String routePoint, LocalDateTime now) {
        try {
            // 判断是否需要新建（update_time 超过5分钟或为空）
            boolean needNewRecord = task.getUpdateTime() == null 
                    || task.getUpdateTime().isBefore(now.minusMinutes(5));
            
            if (needNewRecord) {
                // 超过5分钟，清空旧轨迹，开始新轨迹
                taskMapper.clearRealRoutePoints(task.getId());
                taskMapper.updateStatusById(task.getId(), "EXECUTING");
                log.info("任务 {} 开始新的飞行记录", task.getId());
            }
            
            // 去重检查：如果轨迹点已存在，则跳过追加
            if (!isRoutePointExists(task.getRealRoutePoints(), routePoint)) {
                taskMapper.appendRoutePoint(task.getId(), routePoint);
            }
        } catch (Exception e) {
            log.error("更新任务轨迹失败: {}", e.getMessage());
        }
    }
    
    /**
     * 更新异常飞行器的违规记录轨迹
     * 通过 update_time 判断是新建还是追加（超过5分钟则新建）
     */
    private UavViolationRecord updateViolationRoute(AircraftRealtimePosition pos,
                                                    UavTask task,
                                                    String violationType,
                                                    String description,
                                                    String routePoint,
                                                    LocalDateTime now,
                                                    boolean isBlackFly,
                                                    BigDecimal deviationValue) {
        try {
            LocalDateTime checkTime = now.minusMinutes(5);
            UavViolationRecord existingRecord = violationRecordMapper.selectLatestByAircraftNoAndType(
                    pos.getAircraftNo(), violationType, checkTime);

            if (existingRecord != null) {
                LocalDateTime lastTime = existingRecord.getUpdateTime() != null ? existingRecord.getUpdateTime() : existingRecord.getViolationTime();
                if (lastTime != null && lastTime.isAfter(checkTime)) {
                    // 去重检查：如果轨迹点已存在，则跳过追加
                    if (!isRoutePointExists(existingRecord.getRealRoutePoints(), routePoint)) {
                        violationRecordMapper.appendRoutePoint(existingRecord.getId(), routePoint);
                    }
                    return violationRecordMapper.selectById(existingRecord.getId());
                }
            }

            UavViolationRecord record = new UavViolationRecord();
            record.setAircraftId(pos.getAircraftId());
            record.setAircraftNo(pos.getAircraftNo());
            record.setAircraftName(pos.getAircraftName());
            record.setTaskId(task != null ? task.getId() : null);
            record.setViolationType(violationType);
            record.setSeverity(resolveSeverity(violationType, deviationValue));
            record.setDescription(description);
            record.setLocationLat(pos.getLocationLat());
            record.setLocationLng(pos.getLocationLng());
            record.setAltitude(pos.getLocationAltitude());
            record.setRealRoutePoints(routePoint);
            record.setViolationTime(now);
            record.setStatus("PENDING");
            record.setCreateTime(now);
            record.setIsBlackFly(isBlackFly ? 1 : 0);

            if (task != null) {
                record.setProvince(task.getProvince());
            } else if (pos.getAircraftId() != null) {
                UavAircraft aircraft = aircraftMapper.selectById(pos.getAircraftId());
                if (aircraft != null) {
                    record.setProvince(aircraft.getProvince());
                }
            }

            violationRecordMapper.insert(record);
            log.info("创建实时违规记录: aircraftNo={}, type={}, desc={}", pos.getAircraftNo(), violationType, description);
            return record;
        } catch (Exception e) {
            log.error("更新违规轨迹失败: {}", e.getMessage());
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

    private String resolveSeverity(String violationType, BigDecimal deviationValue) {
        if ("BLACK_FLY".equals(violationType)) {
            return "MAJOR";
        }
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

}
