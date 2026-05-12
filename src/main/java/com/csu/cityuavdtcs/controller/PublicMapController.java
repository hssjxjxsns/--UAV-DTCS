package com.csu.cityuavdtcs.controller;

import com.csu.cityuavdtcs.common.Result;
import com.csu.cityuavdtcs.dto.MapDataDTO;
import com.csu.cityuavdtcs.dto.MapDataV2DTO;
import com.csu.cityuavdtcs.dto.MapSummaryDTO;
import com.csu.cityuavdtcs.dto.AirspacePolygonDTO;
import com.csu.cityuavdtcs.entity.Airspace;
import com.csu.cityuavdtcs.entity.LandingPoint;
import com.csu.cityuavdtcs.entity.UavAircraft;
import com.csu.cityuavdtcs.service.AircraftService;
import com.csu.cityuavdtcs.service.AirspaceService;
import com.csu.cityuavdtcs.service.LandingPointService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/api/public")
public class PublicMapController {

    private final AirspaceService airspaceService;
    private final LandingPointService landingPointService;
    private final AircraftService aircraftService;

    public PublicMapController(AirspaceService airspaceService,
                               LandingPointService landingPointService,
                               AircraftService aircraftService) {
        this.airspaceService = airspaceService;
        this.landingPointService = landingPointService;
        this.aircraftService = aircraftService;
    }

    /**
     * 地图数据聚合接口：空域 + 起降点 + 飞行器
     * 对外公开（走 /api/public 前缀），不需要登录。
     */
    @GetMapping("/map-data")
    public Result<MapDataDTO> getMapData() {
        try {
            List<Airspace> airspaces = airspaceService.getEnabled();
            List<LandingPoint> landingPoints = landingPointService.getEnabled();

            // 飞行器这里不做权限过滤，只返回已审批的飞行器，避免暴露无效数据
            UavAircraft query = new UavAircraft();
            query.setApprovalStatus("APPROVED");
            List<UavAircraft> aircrafts = aircraftService.list(query);

            MapDataDTO dto = new MapDataDTO();
            dto.setAirspaces(airspaces);
            dto.setLandingPoints(landingPoints);
            dto.setAircrafts(aircrafts);

            return Result.success(dto);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/map-data/v2")
    public Result<MapDataV2DTO> getMapDataV2() {
        try {
            List<Airspace> airspaces = airspaceService.getEnabled();
            List<LandingPoint> landingPoints = landingPointService.getEnabled();

            UavAircraft query = new UavAircraft();
            query.setApprovalStatus("APPROVED");
            List<UavAircraft> aircrafts = aircraftService.list(query);

            ObjectMapper mapper = new ObjectMapper();
            List<AirspacePolygonDTO> airspaceDtos = new ArrayList<>();
            for (Airspace a : airspaces) {
                AirspacePolygonDTO dto = new AirspacePolygonDTO();
                dto.setId(a.getId());
                dto.setAirspaceName(a.getAirspaceName());
                dto.setAirspaceType(a.getAirspaceType());
                dto.setAirspaceLevel(a.getAirspaceLevel());
                dto.setMinAltitude(a.getMinAltitude());
                dto.setMaxAltitude(a.getMaxAltitude());
                dto.setShapeType(a.getShapeType());
                dto.setCircleCenter(a.getCircleCenter());
                dto.setCircleRadius(a.getCircleRadius());
                dto.setBoundaryPolygon(a.getBoundaryPolygon());
                dto.setDescription(a.getDescription());
                dto.setNoFlyReason(a.getNoFlyReason());
                dto.setNoFlyStartTime(a.getNoFlyStartTime());
                dto.setNoFlyEndTime(a.getNoFlyEndTime());
                dto.setStatus(a.getStatus());
                dto.setCreateTime(a.getCreateTime());
                dto.setUpdateTime(a.getUpdateTime());

                dto.setBoundaryLatLngs(parseLatLngs(mapper, a.getBoundaryPolygon()));
                airspaceDtos.add(dto);
            }

            MapSummaryDTO summary = new MapSummaryDTO();
            summary.setAirspaces(airspaces.size());
            summary.setLandingPoints(landingPoints.size());
            summary.setOnlineAircrafts((int) aircrafts.stream().filter(a -> a != null && a.getStatus() != null && a.getStatus() == 2).count());
            summary.setPersonalAircrafts((int) aircrafts.stream().filter(this::isPersonalAircraft).count());
            summary.setEnterpriseAircrafts((int) aircrafts.stream().filter(this::isEnterpriseAircraft).count());

            MapDataV2DTO dto = new MapDataV2DTO();
            dto.setAirspaces(airspaceDtos);
            dto.setLandingPoints(landingPoints);
            dto.setAircrafts(aircrafts);
            dto.setSummary(summary);

            return Result.success(dto);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    private List<List<Double>> parseLatLngs(ObjectMapper mapper, String boundaryPolygon) {
        if (boundaryPolygon == null || boundaryPolygon.isEmpty()) return null;
        try {
            JsonNode node = mapper.readTree(boundaryPolygon);

            // 支持旧格式： [{"lat":22.540, "lng":114.055}, ...]
            if (node.isArray() && node.size() >= 3) {
                List<List<Double>> latlngs = new ArrayList<>();
                for (JsonNode p : node) {
                    JsonNode latNode = p.get("lat");
                    JsonNode lngNode = p.get("lng");
                    if (latNode == null || lngNode == null) continue;
                    double lat = latNode.asDouble(Double.NaN);
                    double lng = lngNode.asDouble(Double.NaN);
                    if (Double.isFinite(lat) && Double.isFinite(lng)) {
                        List<Double> pair = new ArrayList<>(2);
                        pair.add(lat);
                        pair.add(lng);
                        latlngs.add(pair);
                    }
                }
                return latlngs.size() >= 3 ? latlngs : null;
            }

            // 支持 GeoJSON 格式： {"type":"Polygon","coordinates":[[[lng,lat],...]]}
            if (node.has("type") && "Polygon".equals(node.get("type").asText())) {
                JsonNode coords = node.get("coordinates");
                if (coords != null && coords.isArray() && coords.size() > 0) {
                    JsonNode ring = coords.get(0); // 取外环
                    if (ring.isArray() && ring.size() >= 3) {
                        List<List<Double>> latlngs = new ArrayList<>();
                        for (JsonNode p : ring) {
                            if (p.isArray() && p.size() >= 2) {
                                double lng = p.get(0).asDouble(Double.NaN);
                                double lat = p.get(1).asDouble(Double.NaN);
                                if (Double.isFinite(lat) && Double.isFinite(lng)) {
                                    List<Double> pair = new ArrayList<>(2);
                                    pair.add(lat); // 存储 [lat, lng] 格式
                                    pair.add(lng);
                                    latlngs.add(pair);
                                }
                            }
                        }
                        return latlngs.size() >= 3 ? latlngs : null;
                    }
                }
            }

            return null;
        } catch (Exception e) {
            return null;
        }
    }

    private boolean isPersonalAircraft(UavAircraft a) {
        if (a == null) return false;
        String t = a.getAircraftType();
        if (t == null) return false;
        return t.contains("个人") || t.contains("多旋翼");
    }

    private boolean isEnterpriseAircraft(UavAircraft a) {
        if (a == null) return false;
        String t = a.getAircraftType();
        if (t == null) return false;
        return t.contains("企业") || t.contains("载人") || t.contains("运输");
    }
}

