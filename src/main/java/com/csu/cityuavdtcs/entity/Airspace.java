package com.csu.cityuavdtcs.entity;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class Airspace {
    private Long id;
    private String airspaceName;
    private String airspaceType; // CONTROLLED-管制区 RESTRICTED-限制区 PROHIBITED-禁飞区 OPEN-开放区
    private String airspaceLevel;
    private Integer minAltitude;
    private Integer maxAltitude;
    private String shapeType; // POLYGON, CIRCLE
    private String circleCenter; // lng,lat
    private Double circleRadius; // meters
    private String boundaryPolygon;
    private String description;
    private String noFlyReason;
    private LocalDateTime noFlyStartTime;
    private LocalDateTime noFlyEndTime;
    private Integer status;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
