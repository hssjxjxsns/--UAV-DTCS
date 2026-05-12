package com.csu.cityuavdtcs.service.impl;

import com.csu.cityuavdtcs.entity.AircraftRealtimePosition;
import com.csu.cityuavdtcs.entity.UavAircraft;
import com.csu.cityuavdtcs.entity.UavTask;
import com.csu.cityuavdtcs.entity.UavViolationRecord;
import com.csu.cityuavdtcs.mapper.AircraftRealtimePositionMapper;
import com.csu.cityuavdtcs.mapper.UavAircraftMapper;
import com.csu.cityuavdtcs.mapper.UavTaskMapper;
import com.csu.cityuavdtcs.mapper.UavViolationRecordMapper;
import com.csu.cityuavdtcs.service.ViolationDetectionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class ViolationDetectionServiceImpl implements ViolationDetectionService {

    private static final Logger log = LoggerFactory.getLogger(ViolationDetectionServiceImpl.class);

    // 高度超限阈值（米）
    private static final int ALTITUDE_EXCEED_THRESHOLD = 50;
    // 违规检测时间窗口（分钟）- 避免重复记录
    private static final int DETECTION_WINDOW_MINUTES = 30;

    private final UavViolationRecordMapper violationMapper;
    private final UavTaskMapper taskMapper;
    private final UavAircraftMapper aircraftMapper;
    private final AircraftRealtimePositionMapper positionMapper;

    public ViolationDetectionServiceImpl(
            UavViolationRecordMapper violationMapper,
            UavTaskMapper taskMapper,
            UavAircraftMapper aircraftMapper,
            AircraftRealtimePositionMapper positionMapper) {
        this.violationMapper = violationMapper;
        this.taskMapper = taskMapper;
        this.aircraftMapper = aircraftMapper;
        this.positionMapper = positionMapper;
    }

    /**
     * 定时任务：每30分钟检测一次违规行为
     */
    @Scheduled(cron = "0 */30 * * * ?")
    @Transactional
    public void detectViolations() {
        log.info("开始执行违规检测任务...");
        try {
            checkAltitudeExceed();
            checkUnapprovedFlight();
            log.info("违规检测任务完成");
        } catch (Exception e) {
            log.error("违规检测任务执行失败", e);
        }
    }

    /**
     * 检测高度超限
     */
    @Override
    public void checkAltitudeExceed() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime windowStart = now.minusMinutes(DETECTION_WINDOW_MINUTES);

        List<UavTask> executingTasks = taskMapper.selectExecutingTasks(null);

        for (UavTask task : executingTasks) {
            if (task.getAircraftId() == null) continue;
            if (task.getAltitude() == null) continue;

            // 检查是否已有相同类型的违规记录
            Long existingCount = violationMapper.countByAircraftAndType(
                    task.getAircraftId(), null, "ALTITUDE_EXCEED", windowStart, now);
            if (existingCount > 0) continue;

            // 从实际航线解析最大高度
            if (task.getRealRoutePoints() == null) continue;

            try {
                Integer maxAltitude = parseMaxAltitude(task.getRealRoutePoints());
                if (maxAltitude == null) continue;

                int exceedAmount = maxAltitude - task.getAltitude();
                if (exceedAmount > ALTITUDE_EXCEED_THRESHOLD) {
                    UavViolationRecord record = new UavViolationRecord();
                    record.setAircraftId(task.getAircraftId());
                    record.setTaskId(task.getId());
                    
                    UavAircraft aircraft = aircraftMapper.selectById(task.getAircraftId());
                    if (aircraft != null) {
                        record.setAircraftNo(aircraft.getAircraftNo());
                        record.setAircraftName(aircraft.getAircraftName());
                        record.setProvince(aircraft.getProvince());
                    }
                    
                    record.setViolationType("ALTITUDE_EXCEED");
                    record.setSeverity(determineSeverity(exceedAmount, ALTITUDE_EXCEED_THRESHOLD));
                    record.setDescription("飞行高度超出审批高度限制");
                    record.setExpectedValue("审批高度: " + task.getAltitude() + "米");
                    record.setActualValue("实际最大高度: " + maxAltitude + "米");
                    record.setDeviationValue(BigDecimal.valueOf(exceedAmount));
                    record.setAltitude(maxAltitude);
                    record.setViolationTime(now);
                    record.setStatus("PENDING");
                    record.setProvince(task.getProvince());
                    
                    violationMapper.insert(record);
                    log.warn("检测到高度超限违规: 任务ID={}, 超出={}米", task.getId(), exceedAmount);
                }
            } catch (Exception e) {
                log.error("检测高度超限失败: 任务ID={}", task.getId(), e);
            }
        }
    }

    /**
     * 检测未审批飞行（有位置数据但无审批任务）
     */
    @Override
    public void checkUnapprovedFlight() {
        // 此功能需要在实际部署时结合外部数据源（如雷达监测数据）
        // 这里简化实现，检测有实时位置但没有审批任务的飞行器
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime windowStart = now.minusMinutes(DETECTION_WINDOW_MINUTES);

        // 获取最近30分钟内的位置数据
        List<AircraftRealtimePosition> recentPositions = positionMapper.selectLatestInTimeRange(windowStart, now);

        for (AircraftRealtimePosition pos : recentPositions) {
            if (pos.getAircraftId() == null) continue;

            // 检查该飞行器是否有正在执行的任务
            List<UavTask> tasks = taskMapper.selectExecutingTasks(null);
            boolean hasActiveTask = tasks.stream()
                    .anyMatch(t -> pos.getAircraftId().equals(t.getAircraftId()));

            if (!hasActiveTask) {
                // 检查是否已有违规记录
                Long existingCount = violationMapper.countByAircraftAndType(
                        pos.getAircraftId(), null, "NO_APPROVAL", windowStart, now);
                if (existingCount > 0) continue;

                UavAircraft aircraft = aircraftMapper.selectById(pos.getAircraftId());
                
                UavViolationRecord record = new UavViolationRecord();
                record.setAircraftId(pos.getAircraftId());
                record.setAircraftNo(pos.getAircraftNo());
                record.setAircraftName(pos.getAircraftName());
                record.setViolationType("NO_APPROVAL");
                record.setSeverity("MODERATE");
                record.setDescription("检测到未审批的飞行活动");
                record.setLocationLat(pos.getLocationLat());
                record.setLocationLng(pos.getLocationLng());
                record.setAltitude(pos.getLocationAltitude());
                record.setViolationTime(now);
                record.setStatus("PENDING");
                if (aircraft != null) {
                    record.setProvince(aircraft.getProvince());
                }
                
                violationMapper.insert(record);
                log.warn("检测到未审批飞行: 飞行器ID={}, 编号={}", pos.getAircraftId(), pos.getAircraftNo());
            }
        }
    }

    @Override
    public List<UavViolationRecord> getViolationList(String province, String status) {
        UavViolationRecord query = new UavViolationRecord();
        query.setProvince(province);
        query.setStatus(status);
        return violationMapper.selectList(query);
    }

    @Override
    public void handleViolation(Long id, Long handlerId, String status, String remark) {
        UavViolationRecord record = new UavViolationRecord();
        record.setId(id);
        record.setHandlerId(handlerId);
        record.setStatus(status);
        record.setHandleRemark(remark);
        record.setHandleTime(LocalDateTime.now());
        violationMapper.updateById(record);
    }

    /**
     * 根据偏离程度确定严重等级
     */
    private String determineSeverity(double actualValue, double threshold) {
        double ratio = actualValue / threshold;
        if (ratio >= 3.0) return "CRITICAL";
        if (ratio >= 2.0) return "MAJOR";
        if (ratio >= 1.5) return "MODERATE";
        return "MINOR";
    }

    /**
     * 解析航线字符串的第一个点
     */
    private BigDecimal[] parseFirstPoint(String routeInfo) {
        try {
            if (routeInfo.contains("[")) {
                int start = routeInfo.indexOf("[");
                int end = routeInfo.indexOf("]");
                if (start >= 0 && end > start) {
                    String coords = routeInfo.substring(start + 1, end);
                    String[] parts = coords.split(",");
                    if (parts.length >= 2) {
                        return new BigDecimal[]{
                                new BigDecimal(parts[0].trim()),
                                new BigDecimal(parts[1].trim())
                        };
                    }
                }
            }
        } catch (Exception e) {
            // ignore
        }
        return null;
    }

    /**
     * 解析航线字符串的最后一个点
     */
    private BigDecimal[] parseLastPoint(String routeInfo) {
        try {
            int lastBracket = routeInfo.lastIndexOf("[");
            int lastEndBracket = routeInfo.lastIndexOf("]");
            if (lastBracket >= 0 && lastEndBracket > lastBracket) {
                String coords = routeInfo.substring(lastBracket + 1, lastEndBracket);
                String[] parts = coords.split(",");
                if (parts.length >= 2) {
                    return new BigDecimal[]{
                            new BigDecimal(parts[0].trim()),
                            new BigDecimal(parts[1].trim())
                    };
                }
            }
        } catch (Exception e) {
            // ignore
        }
        return null;
    }

    /**
     * 解析实际航线中的最大高度
     */
    private Integer parseMaxAltitude(String realRoutePoints) {
        int maxAlt = 0;
        try {
            String[] points = realRoutePoints.split("\\],\\s*\\[");
            for (String pointStr : points) {
                pointStr = pointStr.replace("[", "").replace("]", "").trim();
                if (pointStr.isEmpty()) continue;
                String[] coords = pointStr.split(",");
                if (coords.length >= 3) {
                    int alt = Integer.parseInt(coords[2].trim());
                    if (alt > maxAlt) maxAlt = alt;
                }
            }
        } catch (Exception e) {
            return null;
        }
        return maxAlt > 0 ? maxAlt : null;
    }

    /**
     * 计算两点之间的距离（Haversine公式）
     * @return 距离（米）
     */
    private double haversineDistance(BigDecimal lat1, BigDecimal lng1, BigDecimal lat2, BigDecimal lng2) {
        double earthRadius = 6371000; // 地球半径（米）
        
        double lat1Rad = Math.toRadians(lat1.doubleValue());
        double lat2Rad = Math.toRadians(lat2.doubleValue());
        double deltaLat = Math.toRadians(lat2.subtract(lat1).doubleValue());
        double deltaLng = Math.toRadians(lng2.subtract(lng1).doubleValue());
        
        double a = Math.sin(deltaLat / 2) * Math.sin(deltaLat / 2) +
                Math.cos(lat1Rad) * Math.cos(lat2Rad) *
                Math.sin(deltaLng / 2) * Math.sin(deltaLng / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        
        return earthRadius * c;
    }
}
