package com.csu.cityuavdtcs.dto;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class AirspacePolygonDTO {
    private Long id;
    private String airspaceName;
    private String airspaceType;
    private String airspaceLevel;
    private Integer minAltitude;
    private Integer maxAltitude;
    private String shapeType; // POLYGON, CIRCLE
    private String circleCenter; // lng,lat
    private Double circleRadius; // meters
    private String boundaryPolygon;
    private List<List<Double>> boundaryLatLngs;
    private String description;
    private String noFlyReason;
    private LocalDateTime noFlyStartTime;
    private LocalDateTime noFlyEndTime;
    private Integer status;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}

