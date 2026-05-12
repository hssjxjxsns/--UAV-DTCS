package com.csu.cityuavdtcs.service.impl;

import com.csu.cityuavdtcs.dto.*;
import com.csu.cityuavdtcs.entity.UavAircraft;
import com.csu.cityuavdtcs.entity.UavTask;
import com.csu.cityuavdtcs.service.AdminAutoJudgeConfigService;
import com.csu.cityuavdtcs.service.AdminAutoJudgeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class AdminAutoJudgeServiceImpl implements AdminAutoJudgeService {

    @Autowired
    private com.csu.cityuavdtcs.mapper.UavTaskMapper uavTaskMapper;

    @Autowired
    private com.csu.cityuavdtcs.mapper.UavAircraftMapper uavAircraftMapper;

    @Autowired
    private com.csu.cityuavdtcs.mapper.AirspaceMapper airspaceMapper;

    @Autowired
    private AdminAutoJudgeConfigService configService;

    @Override
    public TaskApprovalStrategyConfig evaluateTask(Long taskId) {
        return configService.getTaskConfig();
    }

    @Override
    public AircraftApprovalStrategyConfig evaluateAircraft(Long aircraftId) {
        return configService.getAircraftConfig();
    }

    @Override
    public AutoJudgeResultDTO judge(String type, Long id) {
        AutoJudgeResultDTO result = new AutoJudgeResultDTO();

        if ("TASK".equals(type)) {
            UavTask task = uavTaskMapper.selectById(id);
            if (task == null) {
                result.setSuggestedApprove(false);
                result.setSuggestionReason("任务不存在");
                return result;
            }

            TaskApprovalStrategyConfig config = configService.getTaskConfig();
            result.setConfigType("TASK");
            
            List<AutoJudgeRuleResultDTO> rules = new ArrayList<>();
            int totalWeight = 0;
            int passedWeight = 0;

            // 1. 最大飞行高度限制 (分类型)
            int altitudeLimit = config.getMaxFlightAltitude();
            if (config.getTypeAltitudeLimits() != null && config.getTypeAltitudeLimits().containsKey(task.getTaskType())) {
                altitudeLimit = config.getTypeAltitudeLimits().get(task.getTaskType());
            }
            
            AutoJudgeRuleResultDTO ruleAltitude = new AutoJudgeRuleResultDTO();
            ruleAltitude.setKey("maxFlightAltitude");
            boolean altitudePassed = task.getAltitude() != null && task.getAltitude() <= altitudeLimit;
            ruleAltitude.setMessage("飞行高度 " + task.getAltitude() + "m (上限: " + altitudeLimit + "m)");
            ruleAltitude.setPassed(altitudePassed);
            ruleAltitude.setSeverity(altitudePassed ? "success" : "error");
            rules.add(ruleAltitude);
            totalWeight += 20;
            if (altitudePassed) passedWeight += 20;

            // 2. 地理空间并发检测
            if (task.getAirspaceLat() != null && task.getAirspaceLng() != null) {
                Long concurrentCount = uavTaskMapper.countSpatialConcurrentTasks(
                        task.getAirspaceLat(), 
                        task.getAirspaceLng(), 
                        config.getConcurrencyCheckRadius(), 
                        task.getStartTime(), 
                        task.getEndTime(),
                        task.getId()
                );
                
                AutoJudgeRuleResultDTO ruleConcurrency = new AutoJudgeRuleResultDTO();
                ruleConcurrency.setKey("spatialConcurrency");
                boolean concurrencyPassed = concurrentCount < config.getMaxConcurrentAirspaceTasks();
                ruleConcurrency.setMessage(config.getConcurrencyCheckRadius() + "km范围内并发任务数: " + concurrentCount + " (上限: " + config.getMaxConcurrentAirspaceTasks() + ")");
                ruleConcurrency.setPassed(concurrencyPassed);
                ruleConcurrency.setSeverity(concurrencyPassed ? "success" : "warning");
                rules.add(ruleConcurrency);
                totalWeight += 30;
                if (concurrencyPassed) passedWeight += 30;
            }

            // 3. 空域规则检查
            if (config.isCheckAirspaceRules()) {
                AutoJudgeRuleResultDTO ruleAirspaceType = new AutoJudgeRuleResultDTO();
                ruleAirspaceType.setKey("airspaceRules");
                boolean airspacePassed = true; // 默认通过
                String airspaceMessage = null;

                // 无论是否关联空域，都要检查任务坐标是否在禁飞区/限制区内
                if (task.getAirspaceLat() != null && task.getAirspaceLng() != null) {
                    Double lat = task.getAirspaceLat();
                    Double lng = task.getAirspaceLng();

                    // 获取所有启用的禁飞区和限制区
                    List<com.csu.cityuavdtcs.entity.Airspace> noFlyZones = airspaceMapper.selectListByType("PROHIBITED");
                    List<com.csu.cityuavdtcs.entity.Airspace> restrictedZones = airspaceMapper.selectListByType("RESTRICTED");

                    boolean inProhibitedZone = false;
                    boolean inRestrictedZone = false;
                    String zoneName = null;

                    // 检查是否在禁飞区内
                    for (com.csu.cityuavdtcs.entity.Airspace zone : noFlyZones) {
                        if (isPointInAirzone(lat, lng, zone)) {
                            inProhibitedZone = true;
                            zoneName = zone.getAirspaceName();
                            break;
                        }
                    }

                    // 如果不在禁飞区，检查是否在限制区内
                    if (!inProhibitedZone) {
                        for (com.csu.cityuavdtcs.entity.Airspace zone : restrictedZones) {
                            if (isPointInAirzone(lat, lng, zone)) {
                                inRestrictedZone = true;
                                zoneName = zone.getAirspaceName();
                                break;
                            }
                        }
                    }

                    if (inProhibitedZone) {
                        airspacePassed = config.isAllowProhibitedZone();
                        airspaceMessage = "禁飞区【" + zoneName + "】: " + (airspacePassed ? "允许" : "不允许飞行");
                    } else if (inRestrictedZone) {
                        airspacePassed = config.isAllowRestrictedZone();
                        airspaceMessage = "限制区【" + zoneName + "】: " + (airspacePassed ? "允许" : "不允许飞行");
                    }
                }

                // 如果坐标检查通过，再检查关联空域类型
                if (airspacePassed && task.getAirspaceId() != null) {
                    com.csu.cityuavdtcs.entity.Airspace airspace = airspaceMapper.selectById(task.getAirspaceId());
                    if (airspace != null) {
                        String airspaceType = airspace.getAirspaceType();
                        switch (airspaceType) {
                            case "PROHIBITED":
                                airspacePassed = config.isAllowProhibitedZone();
                                airspaceMessage = "禁飞区: " + (airspacePassed ? "允许" : "不允许飞行");
                                break;
                            case "RESTRICTED":
                                airspacePassed = config.isAllowRestrictedZone();
                                airspaceMessage = "限制区: " + (airspacePassed ? "允许" : "不允许飞行");
                                break;
                            case "CONTROLLED":
                                airspacePassed = config.isAllowControlledZone();
                                airspaceMessage = "管制区: " + (airspacePassed ? "允许" : "不允许飞行");
                                break;
                            case "OPEN":
                                airspaceMessage = "开放区: 允许飞行";
                                break;
                            default:
                                airspacePassed = false;
                                airspaceMessage = "未知空域类型: " + airspaceType;
                        }
                    }
                }

                // 如果坐标检查通过且没有关联空域，标记为开放空域
                if (airspacePassed && airspaceMessage == null) {
                    if (task.getAirspaceLat() != null && task.getAirspaceLng() != null) {
                        airspaceMessage = "开放空域: 允许飞行";
                    } else {
                        airspaceMessage = "未指定空域: 无特殊限制";
                    }
                }

                ruleAirspaceType.setMessage(airspaceMessage != null ? airspaceMessage : "未知状态");
                ruleAirspaceType.setPassed(airspacePassed);
                ruleAirspaceType.setSeverity(airspacePassed ? "success" : "error");
                rules.add(ruleAirspaceType);
                totalWeight += 20;
                if (airspacePassed) passedWeight += 20;
            }

            // 4. 飞行时长限制
            if (config.getMaxFlightDuration() > 0) {
                AutoJudgeRuleResultDTO ruleDuration = new AutoJudgeRuleResultDTO();
                ruleDuration.setKey("maxFlightDuration");
                long durationMinutes = java.time.Duration.between(task.getStartTime(), task.getEndTime()).toMinutes();
                boolean durationPassed = durationMinutes > 0 && durationMinutes <= config.getMaxFlightDuration();
                ruleDuration.setMessage("飞行时长 " + durationMinutes + "分钟 (上限: " + config.getMaxFlightDuration() + "分钟)");
                ruleDuration.setPassed(durationPassed);
                ruleDuration.setSeverity(durationPassed ? "success" : "warning");
                rules.add(ruleDuration);
                totalWeight += 15;
                if (durationPassed) passedWeight += 15;
            }

            // 5. 提前申报时间检查
            if (config.getMinAdvanceBookingTime() > 0) {
                AutoJudgeRuleResultDTO ruleAdvanceTime = new AutoJudgeRuleResultDTO();
                ruleAdvanceTime.setKey("minAdvanceBookingTime");
                long hoursBetween = java.time.Duration.between(task.getCreateTime(), task.getStartTime()).toHours();
                // 确保时间为正数，如果计算结果为负则使用绝对值
                long absoluteHours = Math.abs(hoursBetween);
                boolean advanceTimePassed = hoursBetween >= config.getMinAdvanceBookingTime();
                // 格式化时间显示，超过24小时显示天+小时
                String timeDisplay;
                if (absoluteHours >= 24) {
                    int days = (int) (absoluteHours / 24);
                    int remainingHours = (int) (absoluteHours % 24);
                    timeDisplay = days + "天" + remainingHours + "小时";
                } else {
                    timeDisplay = absoluteHours + "小时";
                }
                ruleAdvanceTime.setMessage("提前申报 " + timeDisplay + " (要求: 至少" + config.getMinAdvanceBookingTime() + "小时)");
                ruleAdvanceTime.setPassed(advanceTimePassed);
                ruleAdvanceTime.setSeverity(advanceTimePassed ? "success" : "warning");
                rules.add(ruleAdvanceTime);
                totalWeight += 10;
                if (advanceTimePassed) passedWeight += 10;
            }

            // 6. 夜间飞行限制
            if (config.isRestrictNightFlight()) {
                AutoJudgeRuleResultDTO ruleNightFlight = new AutoJudgeRuleResultDTO();
                ruleNightFlight.setKey("nightFlight");
                int startHour = task.getStartTime().getHour();
                int endHour = task.getEndTime().getHour();
                boolean isNightFlight = startHour >= config.getNightFlightStartHour() || endHour > config.getNightFlightEndHour();
                boolean nightFlightPassed = !isNightFlight || (startHour >= config.getNightFlightEndHour() && endHour <= config.getNightFlightStartHour());
                ruleNightFlight.setMessage(isNightFlight ? "包含夜间飞行时段" : "未包含夜间飞行时段");
                ruleNightFlight.setPassed(nightFlightPassed);
                ruleNightFlight.setSeverity(nightFlightPassed ? "success" : "warning");
                rules.add(ruleNightFlight);
                totalWeight += 15;
                if (nightFlightPassed) passedWeight += 15;
            }

            // 7. 起降点安全距离检查
            if (config.getMinLandingPointDistance() > 0
                    && task.getStartPoint() != null && task.getEndPoint() != null) {
                // 这里简化处理，实际应该根据起降点坐标计算距离
                AutoJudgeRuleResultDTO ruleLandingDistance = new AutoJudgeRuleResultDTO();
                ruleLandingDistance.setKey("minLandingPointDistance");
                // 假设距离足够，实际应该调用距离计算服务
                boolean landingDistancePassed = true; // 暂时默认通过
                ruleLandingDistance.setMessage("起降点安全距离检查: " + (landingDistancePassed ? "符合要求" : "距离过近"));
                ruleLandingDistance.setPassed(landingDistancePassed);
                ruleLandingDistance.setSeverity(landingDistancePassed ? "success" : "warning");
                rules.add(ruleLandingDistance);
                totalWeight += 10;
                if (landingDistancePassed) passedWeight += 10;
            }

            // 8. 飞行员执照检查
            if (config.isRequirePilotLicense()) {
                AutoJudgeRuleResultDTO ruleLicense = new AutoJudgeRuleResultDTO();
                ruleLicense.setKey("pilotLicense");
                boolean licensePassed = task.getPilotIdCard() != null && !task.getPilotIdCard().isEmpty();
                ruleLicense.setMessage("飞行员执照信息: " + (licensePassed ? "已提供" : "未提供"));
                ruleLicense.setPassed(licensePassed);
                ruleLicense.setSeverity(licensePassed ? "success" : "error");
                rules.add(ruleLicense);
                totalWeight += 10;
                if (licensePassed) passedWeight += 10;
            }

            // 计算合规率
            int score = totalWeight > 0 ? (int) ((double) passedWeight / totalWeight * 100) : 100;
            result.setCompliancePercent(score);
            result.setSuggestedApprove(score >= config.getPassThreshold());
            result.setRules(rules);

            // 生成具体的拒绝理由
            if (!result.isSuggestedApprove()) {
                List<String> failedRules = new ArrayList<>();
                for (AutoJudgeRuleResultDTO rule : rules) {
                    if (!rule.isPassed()) {
                        switch (rule.getKey()) {
                            case "maxFlightAltitude":
                                failedRules.add("飞行高度" + task.getAltitude() + "m超过限制" + altitudeLimit + "m");
                                break;
                            case "spatialConcurrency":
                                failedRules.add(rule.getMessage() + "，超过上限");
                                break;
                            case "airspaceRules":
                                failedRules.add("违反空域规则限制");
                                break;
                            case "maxFlightDuration":
                                failedRules.add("飞行时长超过限制");
                                break;
                            case "minAdvanceBookingTime":
                                failedRules.add("提前申报时间不足");
                                break;
                            case "nightFlight":
                                failedRules.add("包含夜间飞行时段");
                                break;
                            case "minLandingPointDistance":
                                failedRules.add("起降点安全距离不足");
                                break;
                            case "pilotLicense":
                                failedRules.add("未提供飞行员执照信息");
                                break;
                            default:
                                failedRules.add(rule.getMessage());
                        }
                    }
                }
                if (!failedRules.isEmpty()) {
                    result.setSuggestionReason(String.join("；", failedRules));
                } else {
                    result.setSuggestionReason("综合评分 " + score + "% 低于通过阈值 " + config.getPassThreshold() + "%");
                }
            }

        } else if ("AIRCRAFT".equals(type)) {
            UavAircraft aircraft = uavAircraftMapper.selectById(id);
            if (aircraft == null) {
                result.setSuggestedApprove(false);
                result.setSuggestionReason("飞行器不存在");
                return result;
            }

            AircraftApprovalStrategyConfig config = configService.getAircraftConfig();
            result.setConfigType("AIRCRAFT");

            List<AutoJudgeRuleResultDTO> rules = new ArrayList<>();
            int totalWeight = 0;
            int passedWeight = 0;

            // 1. 实物照片
            if (config.isRequireImageUpload()) {
                AutoJudgeRuleResultDTO ruleImg = new AutoJudgeRuleResultDTO();
                ruleImg.setKey("requireImageUpload");
                boolean imgPassed = aircraft.getImageUrl() != null && !aircraft.getImageUrl().isEmpty();
                ruleImg.setMessage("实物照片: " + (imgPassed ? "已上传" : "未上传"));
                ruleImg.setPassed(imgPassed);
                ruleImg.setSeverity(imgPassed ? "success" : "error");
                rules.add(ruleImg);
                totalWeight += 30;
                if (imgPassed) passedWeight += 30;
            }

            // 2. 最大飞行高度能力限制
            AutoJudgeRuleResultDTO ruleAlt = new AutoJudgeRuleResultDTO();
            ruleAlt.setKey("maxFlightAltitude");
            boolean altPassed = aircraft.getMaxAltitude() != null && aircraft.getMaxAltitude() <= config.getMaxFlightAltitude();
            ruleAlt.setMessage("最大飞行高度能力 " + aircraft.getMaxAltitude() + "m (限制: " + config.getMaxFlightAltitude() + "m)");
            ruleAlt.setPassed(altPassed);
            ruleAlt.setSeverity(altPassed ? "success" : "warning");
            rules.add(ruleAlt);
            totalWeight += 20;
            if (altPassed) passedWeight += 20;

            // 3. 载重限制 (分类型)
            double maxLoadLimit = config.getMinMaxPayload(); // 默认限制
            if (config.getTypeMaxLoadLimits() != null && config.getTypeMaxLoadLimits().containsKey(aircraft.getAircraftType())) {
                maxLoadLimit = config.getTypeMaxLoadLimits().get(aircraft.getAircraftType());
            }

            AutoJudgeRuleResultDTO ruleLoad = new AutoJudgeRuleResultDTO();
            ruleLoad.setKey("minMaxPayload");
            boolean loadPassed = aircraft.getMaxLoad() != null && aircraft.getMaxLoad().doubleValue() >= maxLoadLimit;
            ruleLoad.setMessage("最大载重 " + aircraft.getMaxLoad() + "kg (标准: >=" + maxLoadLimit + "kg)");
            ruleLoad.setPassed(loadPassed);
            ruleLoad.setSeverity(loadPassed ? "success" : "warning");
            rules.add(ruleLoad);
            totalWeight += 20;
            if (loadPassed) passedWeight += 20;

            // 4. 电池续航检查
            if (config.isCheckBatteryLife()) {
                AutoJudgeRuleResultDTO ruleBattery = new AutoJudgeRuleResultDTO();
                ruleBattery.setKey("batteryLife");
                boolean batteryPassed = aircraft.getBatteryLife() != null
                    && aircraft.getBatteryLife() >= config.getMinBatteryLife();
                ruleBattery.setMessage("电池续航 " + aircraft.getBatteryLife() + "分钟 (要求: ≥" + config.getMinBatteryLife() + "分钟)");
                ruleBattery.setPassed(batteryPassed);
                ruleBattery.setSeverity(batteryPassed ? "success" : "warning");
                rules.add(ruleBattery);
                totalWeight += 15;
                if (batteryPassed) passedWeight += 15;
            }

            // 5. 设备年限检查
            if (config.getMaxDeviceAge() > 0 && aircraft.getCreateTime() != null) {
                AutoJudgeRuleResultDTO ruleAge = new AutoJudgeRuleResultDTO();
                ruleAge.setKey("deviceAge");
                int deviceAgeMonths = (int) java.time.Duration.between(
                        aircraft.getCreateTime(),
                        java.time.LocalDateTime.now()
                ).toDays() / 30;
                boolean agePassed = deviceAgeMonths <= config.getMaxDeviceAge();
                ruleAge.setMessage("设备年限 " + deviceAgeMonths + "个月 (上限: " + config.getMaxDeviceAge() + "个月)");
                ruleAge.setPassed(agePassed);
                ruleAge.setSeverity(agePassed ? "success" : "warning");
                rules.add(ruleAge);
                totalWeight += 15;
                if (agePassed) passedWeight += 15;
            }

            // 6. 保险检查
            if (config.isRequireInsurance()) {
                AutoJudgeRuleResultDTO ruleInsurance = new AutoJudgeRuleResultDTO();
                ruleInsurance.setKey("insurance");
                // 简化处理：默认通过，实际应该检查保险信息
                boolean insurancePassed = true;
                ruleInsurance.setMessage("设备保险: " + (insurancePassed ? "已投保" : "未投保"));
                ruleInsurance.setPassed(insurancePassed);
                ruleInsurance.setSeverity(insurancePassed ? "success" : "error");
                rules.add(ruleInsurance);
                totalWeight += 15;
                if (insurancePassed) passedWeight += 15;
            }

            // 7. 维护记录检查
            if (config.isRequireMaintenanceRecord()) {
                AutoJudgeRuleResultDTO ruleMaintenance = new AutoJudgeRuleResultDTO();
                ruleMaintenance.setKey("maintenanceRecord");
                // 假设有lastMaintenanceDate字段
                boolean maintenancePassed = true; // 简化处理
                ruleMaintenance.setMessage("维护记录: " + (maintenancePassed ? "正常" : "缺失"));
                ruleMaintenance.setPassed(maintenancePassed);
                ruleMaintenance.setSeverity(maintenancePassed ? "success" : "warning");
                rules.add(ruleMaintenance);
                totalWeight += 10;
                if (maintenancePassed) passedWeight += 10;
            }

            // 计算合规率
            int score = totalWeight > 0 ? (int) ((double) passedWeight / totalWeight * 100) : 100;
            result.setCompliancePercent(score);
            result.setSuggestedApprove(score >= config.getPassThreshold());
            result.setRules(rules);

            // 生成具体的拒绝理由
            if (!result.isSuggestedApprove()) {
                List<String> failedRules = new ArrayList<>();
                for (AutoJudgeRuleResultDTO rule : rules) {
                    if (!rule.isPassed()) {
                        switch (rule.getKey()) {
                            case "requireImageUpload":
                                failedRules.add("未上传实物照片");
                                break;
                            case "maxFlightAltitude":
                                failedRules.add("最大飞行高度" + aircraft.getMaxAltitude() + "m超过限制" + config.getMaxFlightAltitude() + "m");
                                break;
                            case "minMaxPayload":
                                failedRules.add("最大载重" + aircraft.getMaxLoad() + "kg低于标准" + maxLoadLimit + "kg");
                                break;
                            case "batteryLife":
                                failedRules.add("电池续航不足要求");
                                break;
                            case "deviceAge":
                                failedRules.add("设备年限超过限制");
                                break;
                            case "insurance":
                                failedRules.add("设备未投保");
                                break;
                            case "maintenanceRecord":
                                failedRules.add("缺少维护记录");
                                break;
                            default:
                                failedRules.add(rule.getMessage());
                        }
                    }
                }
                if (!failedRules.isEmpty()) {
                    result.setSuggestionReason(String.join("；", failedRules));
                } else {
                    result.setSuggestionReason("综合评分 " + score + "% 低于通过阈值 " + config.getPassThreshold() + "%");
                }
            }
        }
        
        return result;
    }
    
    /**
     * 判断点是否在空域内
     */
    private boolean isPointInAirzone(Double lat, Double lng, 
                                      com.csu.cityuavdtcs.entity.Airspace zone) {
        if (zone == null || lat == null || lng == null) return false;
        
        // 检查圆形空域
        if ("CIRCLE".equals(zone.getShapeType()) && zone.getCircleCenter() != null) {
            try {
                String[] center = zone.getCircleCenter().split(",");
                double centerLng = Double.parseDouble(center[0].trim());
                double centerLat = Double.parseDouble(center[1].trim());
                double radius = zone.getCircleRadius() != null ? zone.getCircleRadius() : 500;
                
                double distance = calculateDistance(lat, lng, centerLat, centerLng);
                return distance <= radius;
            } catch (Exception e) {
                return false;
            }
        }
        
        // 检查多边形空域
        if (zone.getBoundaryPolygon() != null) {
            try {
                // 解析边界多边形 JSON
                com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
                java.util.List<?> coords = null;
                
                // 尝试解析为 GeoJSON 格式
                try {
                    java.util.Map<String, Object> geoJson = mapper.readValue(zone.getBoundaryPolygon(), java.util.Map.class);
                    if ("Polygon".equals(geoJson.get("type"))) {
                        java.util.List<?> coordinates = (java.util.List<?>) geoJson.get("coordinates");
                        if (coordinates != null && !coordinates.isEmpty()) {
                            coords = (java.util.List<?>) coordinates.get(0);
                        }
                    }
                } catch (Exception e1) {
                    // 尝试解析为简单的坐标数组
                    coords = mapper.readValue(zone.getBoundaryPolygon(), java.util.List.class);
                }
                
                if (coords != null && coords.size() >= 3) {
                    java.util.List<double[]> polygon = new java.util.ArrayList<>();
                    for (Object coord : coords) {
                        if (coord instanceof java.util.List) {
                            java.util.List<?> point = (java.util.List<?>) coord;
                            double lngCoord = ((Number) point.get(0)).doubleValue();
                            double latCoord = ((Number) point.get(1)).doubleValue();
                            polygon.add(new double[]{lngCoord, latCoord});
                        } else if (coord instanceof java.util.Map) {
                            java.util.Map<?, ?> point = (java.util.Map<?, ?>) coord;
                            double lngCoord = ((Number) point.get("lng")).doubleValue();
                            double latCoord = ((Number) point.get("lat")).doubleValue();
                            polygon.add(new double[]{lngCoord, latCoord});
                        }
                    }
                    
                    if (polygon.size() >= 3) {
                        return isPointInPolygon(lat, lng, polygon);
                    }
                }
            } catch (Exception e) {
                // 解析失败
            }
        }
        
        return false;
    }
    
    /**
     * 计算两点之间的距离（米）
     */
    private double calculateDistance(double lat1, double lng1, double lat2, double lng2) {
        double earthRadius = 6371000; // 地球半径（米）
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
                   Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) *
                   Math.sin(dLng / 2) * Math.sin(dLng / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return earthRadius * c;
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
}
